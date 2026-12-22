# Fullpower（满血模型）设计说明书

> 适用代码：`backend/src/main/java/com/polyauth/service/fullpower/`
> 配置：`backend/src/main/resources/application-fullpower.yml`
> 启动 Profile：`fullpower`，默认端口 `8081`

## 1. 设计定位与边界

Fullpower（满血模型）是与其他设计模式（`service/structured`、`service/ddd`）**互相独立的第三种设计实现**，位于独立的 `service/fullpower/` 包中，用 **Spring WebFlux + Spring Data R2DBC** 独立部署的高频只读权限服务：

- 独立进程、独立端口（默认 8081），与主 MVC 应用共享同一 MySQL 数据库与权限事实；
- 只提供**高频只读查询 API**：权限列表、单权限判定、用户有效角色编码；
- 不承担写路径、审计写入、令牌签发等管理功能；管理写操作仍由主 MVC 应用（structured / ddd 策略）完成；
- 以 `AnnotationConfigReactiveWebServerApplicationContext` 运行 Spring WebFlux 响应式栈（`spring.main.web-application-type=reactive`），数据访问全部为非阻塞 Spring Data R2DBC（客户端基于 Reactor Netty）。

## 2. 独立文件结构

```text
backend/src/main/java/com/polyauth/service/
├── structured/          # 结构化设计（独立）
├── ddd/                 # DDD 设计（独立）
├── fullpower/           # Fullpower 满血模型设计（独立）
│   ├── FullpowerApplication.java
│   ├── config/FullpowerSecurityConfiguration.java
│   ├── functional/
│   │   ├── FullpowerPermissionRoutes.java
│   │   └── FullpowerPermissionHandler.java
│   └── repository/FullpowerPermissionReadRepository.java
└── functional/          # 共享函数式规则核心（约束/签名）
```

架构测试 `CodingConventionArchitectureTest.fullpowerIsIndependentFromOtherDesigns` 会校验 `service/fullpower` 不依赖 `service.ddd`、`service.structured`、`jakarta.persistence`、`JpaRepository` 或 `infrastructure`，保证设计模式互相独立且可从目录结构直接识别。

## 3. 技术栈与启动配置

### 3.1 代码组成

| 文件 | 职责 |
|---|---|
| `FullpowerApplication` | 独立启动入口；`scanBasePackages=com.polyauth.service.fullpower`；排除 JDBC/DataSource/Druid/JPA/Mongo/Redis 自动配置，只保留 WebFlux + R2DBC |
| `config/FullpowerSecurityConfiguration` | `@EnableWebFluxSecurity`，`SecurityWebFilterChain` 关闭 CSRF，声明内网只读接口放行策略 |
| `functional/FullpowerPermissionRoutes` | `RouterFunction<ServerResponse>` 函数式路由声明 |
| `functional/FullpowerPermissionHandler` | 参数校验、调用 R2DBC 仓储、组装 JSON 响应 |
| `repository/FullpowerPermissionReadRepository` | 基于 Spring Data R2DBC `DatabaseClient` 的只读查询（递归 CTE） |

### 3.2 配置要点（`application-fullpower.yml`）

```yaml
server:
  port: ${FULLPOWER_PORT:8081}
spring:
  main:
    web-application-type: reactive
  autoconfigure:
    exclude:
      - org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration
      - com.alibaba.druid.spring.boot3.autoconfigure.DruidDataSourceAutoConfigure
      - org.springframework.boot.actuate.autoconfigure.jdbc.DataSourceHealthContributorAutoConfiguration
      - org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration
      - org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration
      - org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration
      - org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration
  webflux:
    base-path: /api/v1
  r2dbc:
    url: ${R2DBC_URL:r2dbc:mysql://localhost:3306/iam_platform}
    username: ${DB_USERNAME:root}
    password: ${DB_PASSWORD:root}
  cache:
    type: none
app:
  fullpower:
    enabled: true
```

### 3.3 本地启动

```bash
# Maven 插件方式
cd backend
./mvnw -Dstart-class=com.polyauth.service.fullpower.FullpowerApplication \
  -Dspring-boot.run.profiles=fullpower spring-boot:run

# 可执行 JAR 方式（通过 PropertiesLauncher 指定 Fullpower 主类）
java -Dloader.main=com.polyauth.service.fullpower.FullpowerApplication \
  -cp backend/target/polyauth-backend-1.0.0-SNAPSHOT.jar \
  org.springframework.boot.loader.launch.PropertiesLauncher \
  --spring.profiles.active=fullpower
```

> 仓库 `pom.xml` 的默认 `start-class` 为 `com.polyauth.PolyAuthApplication`，可通过 `-Dstart-class=...` 覆盖；Docker 入口脚本通过 `APP_MAIN_CLASS` + `PropertiesLauncher` 启动 reactive 进程。

## 4. 架构与调用链

```text
HTTP GET /api/v1/reactive/**
  → FullpowerPermissionRoutes（RouterFunction 路由匹配）
  → FullpowerPermissionHandler（参数解析/校验、响应组装）
  → FullpowerPermissionReadRepository（DatabaseClient，参数绑定）
  → MySQL iam_user_role / iam_role_parent / iam_role / iam_role_permission
         / iam_permission / iam_system
  → Mono/Flux JSON 响应
```

- 无阻塞链路：路由、Handler、Repository 全部返回 `Mono`/`Flux`；
- 无 JPA Entity：使用 R2DBC 原生 SQL 投影（`PermissionView` record）；
- 无写事务与审计写入；只读查询直接复用主应用写入的权限事实表。

## 5. 接口契约

基础路径：`/api/v1`（`spring.webflux.base-path`）。

| 方法 | 路径 | 参数 | 返回示例 |
|---|---|---|---|
| GET | `/reactive/permissions` | `userId`（必填正整数）、`systemCode`（默认 `ADMIN`） | `{"userId":1,"systemCode":"ADMIN","permissions":[{"permissionId":10000,"permissionCode":"ADMIN_LOGIN","permissionName":"登录管理后台"}]}` |
| GET | `/reactive/permissions/check` | `userId`、`permissionCode` 必填，`systemCode` 默认 `ADMIN` | `{"userId":1,"systemCode":"ADMIN","permissionCode":"MENU_ROLE","allowed":true}` |
| GET | `/reactive/users/{userId}/roles` | 路径参数 `userId` | `{"userId":1,"roles":["admin","SUPER_ADMIN"]}` |

边界与异常：

- `userId` 缺失、非数字或 ≤ 0 → HTTP 400 `{"message":"userId 必须为正整数"}`；
- `check` 缺少 `userId` 或 `permissionCode` → HTTP 400 `{"message":"userId 与 permissionCode 不能为空"}`；
- 无权限/无数据时返回空数组或 `allowed=false`，不抛业务异常。

## 6. R2DBC 查询设计

`FullpowerPermissionReadRepository` 使用公共递归 CTE 展开角色继承链：

```sql
WITH RECURSIVE role_tree AS (
    SELECT role_id FROM iam_user_role
    WHERE user_id = :userId AND status = 'ACTIVE'
    UNION
    SELECT rp.parent_id FROM iam_role_parent rp
    JOIN role_tree rt ON rp.role_id = rt.role_id
)
```

- **权限列表**：`role_tree` → `iam_role_permission` → `iam_permission` → `iam_system`，过滤 `system_code`、`is_deleted=0`、`status='ACTIVE'`，按 `permission_code` 排序；
- **权限判定**：调用 `findPermissions` 后 `any(view -> view.permissionCode().equals(permissionCode))`，一次流式扫描完成；
- **角色编码**：`role_tree` → `iam_role`，过滤 `is_deleted=0` 与 `ACTIVE`，去重排序。

设计收益：一次递归查询替代“多次查询 + 内存循环”，避免 N+1；全部使用参数绑定 `:userId` / `:systemCode` 防止注入。

## 7. 安全与部署

### 7.1 安全边界

- `FullpowerSecurityConfiguration` 关闭 CSRF、放行请求，定位为**内网高频只读查询进程**；对外暴露时由网关或主应用令牌体系统一鉴权，不直接面向公网匿名开放。
- 查询只读，不暴露用户密码、密文、签名等敏感字段，仅返回权限编码/名称与角色编码。

### 7.2 Docker Swarm 部署

在 `deploy/iam-stack.yml` 中定义 `fullpower` 服务（运行后服务名为 `iam_fullpower`，与 `iam_app`/`iam_oop` 并列）：

- 镜像：`swr.cn-north-4.myhuaweicloud.com/ooad-mytx/iam-oop-app:rel-20261222-fullpower2`
- 启动参数：`APP_MAIN_CLASS=com.polyauth.service.fullpower.FullpowerApplication`、`SPRING_PROFILES_ACTIVE=fullpower`、`R2DBC_URL=r2dbc:mysql://mysql:3306/iam_platform`、`DB_USERNAME=iam_app`、`JAVA_OPTS=-Xms128m -Xmx256m ...`
- 网络别名：`fullpower`（`iam-net`），容器端口 `8081`，Swarm 发布端口 `8083`
- 资源限制：512M 上限 / 128M 预留；健康检查 `curl -fsS http://127.0.0.1:8081/api/v1/reactive/users/1/roles`
- 部署节点：`node.hostname == manage2`

集群内访问：`http://fullpower:8081/api/v1/reactive/...`，或任意 Swarm 节点 `http://127.0.0.1:8083/api/v1/reactive/...`。

## 8. 与结构化 / DDD MVC 的对比

| 维度 | 结构化 MVC | DDD MVC | Fullpower（独立设计包） |
|---|---|---|---|
| 入口 | `PolyAuthApplication`（Spring MVC） | `PolyAuthApplication` + `app.backend-strategy=ddd` | `FullpowerApplication`（WebFlux） |
| 中心抽象 | Service 事务脚本 | 聚合/领域服务/用例/端口 | `RouterFunction` + Handler + R2DBC 仓储 |
| Web 栈 | Servlet / Tomcat | Servlet / Tomcat | Spring WebFlux 响应式 Web 栈 |
| 数据访问 | Spring Data JPA（阻塞） | 领域仓储端口 + JPA Adapter（阻塞） | Spring Data R2DBC `DatabaseClient`（非阻塞） |
| 角色继承 | `DecisionService` 内存 BFS/DFS | `RoleHierarchy` 领域服务 | 递归 CTE 一次查询 |
| 写能力 | 完整 | 完整 | 无（只读高频查询） |
| 日志/缓存 | MongoDB 日志、Spring Cache | MongoDB 日志、Spring Cache | 不写日志、`cache.type=none` |
| 适用场景 | 事务脚本、快速排障 | 复杂领域规则、可替换实现 | 高频权限查询、低延迟非阻塞 |

## 9. 测试与验证

- `FullpowerPermissionHandlerTest`（WebTestClient + Mock Repository）：覆盖权限列表、`check` 非法参数 400、角色编码接口；
- 本地/服务器验证：
  - `GET /api/v1/reactive/permissions?userId=1&systemCode=ADMIN` 返回管理员权限列表；
  - `GET /api/v1/reactive/permissions/check?userId=1&systemCode=ADMIN&permissionCode=MENU_ROLE` 返回 `allowed=true`；
  - `GET /api/v1/reactive/users/1/roles` 返回 `["admin","SUPER_ADMIN"]`；
  - 非法参数 `userId=bad` 返回 HTTP 400。


## 10. 七大设计原则分析

| 设计原则 | Fullpower 中的落地 |
|---|---|
| 单一职责原则（SRP） | `FullpowerPermissionRoutes` 只声明路由；`FullpowerPermissionHandler` 只做参数校验与响应组装；`FullpowerPermissionReadRepository` 只做 R2DBC 查询；`FullpowerSecurityConfiguration` 只负责 WebFlux 安全配置 |
| 开闭原则（OCP） | 新增高频查询只需在 `FullpowerPermissionRoutes` 追加路由并扩展 Handler/Repository，不修改主 MVC 应用与结构化/DDD 业务代码 |
| 里氏替换原则（LSP） | Fullpower 的 3 个只读接口与主 MVC 权限查询接口保持相同权限语义（角色继承展开、系统/状态过滤、权限编码输出），可替换主查询链路承担高频读流量 |
| 接口隔离原则（ISP） | Fullpower 只暴露权限列表、权限判定、有效角色编码 3 个细粒度只读接口，不依赖/不暴露用户、审计、角色写入等无关能力 |
| 依赖倒置原则（DIP） | Handler 依赖 `FullpowerPermissionReadRepository` 抽象查询方法，底层使用 Spring Data R2DBC `DatabaseClient`；通过独立配置与自动配置排除与 JPA/DataSource 解耦 |
| 合成复用原则（CRP） | 复用同一 MySQL 权限事实表与权限语义，通过组合独立组件（RouterFunction + Handler + R2DBC 仓储）实现，不继承主 MVC 的 Controller/Service |
| 迪米特法则（LoD） | 外部只需了解 3 个只读 HTTP 端点，不感知数据库表结构与角色继承实现；Handler 不直接操作 SQL，Repository 只返回 `PermissionView` 投影 |
