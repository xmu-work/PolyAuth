# DDD 设计说明书（领域驱动设计）

> 适用代码：`backend/src/main/java/com/polyauth/service/ddd/`（Fullpower 满血模型独立位于并列的 `service/fullpower/`）
> 启动策略：`--app.backend-strategy=ddd`
> 共享契约：`api`、`service.port`、`infrastructure`、`service.functional`

## 1. 设计定位

DDD 后端以**领域模型 + 应用用例 + 端口/适配器**为中心：

- `service.ddd.domain`：聚合根、只读模型、领域服务、领域异常、仓储端口；
- `service.ddd.application`：用例编排、命令与结果模型、应用端口；
- `service.ddd.adapter`：实现 `service.port` 用例接口，把 HTTP 层调用委派给用例；
- `infrastructure.persistence.ddd` 与 `infrastructure.crypto` / `mongo`：适配器实现领域仓储与应用端口。

依赖方向严格单向：

```text
api → service.port → service.ddd.adapter → service.ddd.application → service.ddd.domain
                                              ↑ 端口实现
                 infrastructure.persistence.ddd.adapter / crypto / mongo / cache
```

`CodingConventionArchitectureTest` 会扫描 `service/ddd/application` 与 `service/ddd/domain`，禁止其引用 `jakarta.persistence`、`JpaRepository`、`com.polyauth.infrastructure` 等持久化实现。

## 2. 领域模型

### 2.1 核心聚合与领域对象

| 领域对象 | 位置 | 职责与不变量 |
|---|---|---|
| `UserAccount` | `domain/model/UserAccount.java` | 账号状态机（NORMAL/DISABLED/SEALED/LOCKED）、登录时间与密码变更行为、封存不可逆 |
| `Role` | `domain/model/Role.java` | 角色信息、状态与多父角色集合；禁止继承自身；`update` 校验状态与继承 |
| `RoleGrant` | `domain/model/RoleGrant.java` | 用户-角色授权事实：生效/失效时间、状态、撤销、重新激活 |
| `RolePermissionGrant` | `domain/model/RolePermissionGrant.java` | 角色-权限绑定值对象 |
| `RoleExclusion` | `domain/model/RoleExclusion.java` | 规范化二元互斥关系（`role_id < excluded_role_id`），`peerOf` 取对端 |
| `Organization` | `domain/model/Organization.java` | 组织树节点、`ancestors` 路径与层级约束 |
| `TokenSession` | `domain/model/TokenSession.java` | 令牌会话签发、过期与撤销 |
| `BusinessSystem` / `PermissionNode` / `ApiEndpoint` | `domain/model/` | 多系统、前端权限树节点与 API 目录 |
| `PermissionFact` / `ExternalAuditRecord` / `AuditEntry` / `AuditQuery` | `domain/model/` | 权限判定事实与审计查询只读模型 |

### 2.2 领域服务

| 领域服务 | 职责 |
|---|---|
| `RoleHierarchy` | 沿 `iam_role_parent` 展开启用祖先角色、过滤停用角色、检测多继承成环（`ensureNoCycle`） |
| `PermissionResolver` | 无状态权限聚合与 `allowed_action` 覆盖判定（功能权限交集/覆盖计算） |

### 2.3 领域仓储端口

`domain/repository/`：`RoleRepository`、`UserAccountRepository`、`RoleGrantRepository`、`RolePermissionRepository`、`RoleExclusionRepository`、`OrganizationRepository`、`TokenSessionRepository`、`PermissionCatalogRepository`、`PermissionAdministrationRepository`、`ApiAdministrationRepository`、`OperationCatalogRepository`、`SystemRepository`、`ApiPermissionLookup`、`AuditQueryRepository`、`ExternalAuditLogRepository`。

仓储只接收/返回领域模型或 JDK 容器（`List`/`Optional`/`DomainPage`），不暴露 JPA Entity。

## 3. 应用层

### 3.1 用例清单

| 用例 | 职责 | 对应端口实现 |
|---|---|---|
| `AuthenticationUseCase` | 登录、令牌校验/吊销、改密；BCrypt 校验与历史格式兼容升级 | `DddAuthService` |
| `AccountManagementUseCase` | 创建账号、分页、状态变更/封存、调岗、加解密视图 | `DddAccountService` |
| `RoleManagementUseCase` | 角色 CRUD/软删除、多继承防环、授予/回收、权限绑定、互斥、RBAC2 约束校验、缓存失效与审计 | `DddRoleService` |
| `RelationConstraintManagementUseCase` | RBAC2 约束查询/新建/删除 | 直接实现 `RelationConstraintUseCase` |
| `PermissionAccessUseCase` | 有效权限集合、高效鉴权判定、角色编码查询 | `DddDecisionService` |
| `PermissionCatalogUseCase` / `OperationAccessUseCase` / `ApiCatalogUseCase` | 权限树、API 映射、按 `operationId` 判定 | `DddPermissionService` / `DddApiService` |
| `SystemManagementUseCase` | 接入系统登记与查询 | `DddSystemService` |
| `OrganizationUseCase` | 组织树维护、移动防成环 | `DddOrganizationService` |
| `IdentityAccessUseCase` | 外部 8 接口、部门分页、用户查询 | `DddIdentityService` |
| `AuditQueryUseCase` | 统一日志分页与导出 | `DddLogService` |
| `OpenApiAuthenticator` | 接入方 HMAC 签名与重放防护 | `DddOpenApiService` |

### 3.2 应用端口

- 仓储端口：见 2.3；
- 应用端口：`AccountCrypto`、`NameCipher`、`PasswordVerifier`、`TokenSecretHasher`、`AccessTokenIssuer`、`AuditTrail`、`IdempotencyStore`、`ReplayGuard`、`RelationConstraintPort`；
- 命令与结果模型：`CreateRoleCommand`、`GrantRoleCommand`、`UpdateRoleCommand`、`LoginCommand`、`LoginResult`、`AuthenticatedPrincipal` 等，只存在于 `application` 层。

## 4. 端口与适配器

### 4.1 用例适配器（`service/ddd/adapter/*`）

每个适配器实现 `service.port` 的对应 UseCase，把共享 Controller 的调用转换为 Command/查询并委派给应用用例；返回结果再映射回 `port` 的 Data/VO 模型（如 `DddRoleService.toEntity/toGrant`）。

### 4.2 持久化适配器（`infrastructure/persistence/ddd/adapter/*`）

- `JpaRoleRepositoryAdapter` / `JpaUserAccountRepositoryAdapter` / `JpaRoleGrantRepositoryAdapter` / `JpaRolePermissionRepositoryAdapter` 等实现领域仓储端口；
- 内部使用 `infrastructure/persistence/ddd/entity` 与 `Spring Data JpaRepository`，由 `infrastructure/persistence/ddd/mapper`（`RoleMapper`、`UserAccountMapper`、`RoleGrantMapper`、`CatalogMapper`、`OrganizationMapper`、`TokenSessionMapper`）完成 Entity ↔ Domain 映射；
- 用户信息、用户-角色关系、角色-权限关系在适配器写入时调用 `RelationSignatureService` 签名、读取时验签；
- `DddPersistenceConfiguration` 按 `app.backend-strategy=ddd` 只装载 DDD 实体与 Repository。

### 4.3 其他基础设施适配器

- 密码学：`AesNameCipher`、`Pbkdf2PasswordVerifier`（优先 BCrypt 并兼容历史 PBKDF2）、`HmacTokenSecretHasher`；
- 日志：`MongoAuditTrailAdapter`、`MongoAuditQueryRepositoryAdapter`、`MongoExternalAuditLogRepositoryAdapter`（`LOG_STORE=mongodb` 默认）；`JpaAuditTrailAdapter` 等作为 JPA 回退；
- 缓存：`PermissionAccessUseCase` 的 `@Cacheable("permissionIds"/"userRoleCodes")` 与 `RoleManagementUseCase` 的 `@CacheEvict`；
- 约束存储：`JdbcRelationConstraintStore` 实现 `RelationConstraintPort` 与 `RelationConstraintStore`。

## 5. 关键流程

### 5.1 登录认证

```text
IdentityAuthController.login → DddAuthService → AuthenticationUseCase.login
  → UserAccountRepository.findByUserNo
  → PasswordVerifier.verify（AesNameCipher/Pbkdf2PasswordVerifier → CryptoComponent）
  → AccessTokenIssuer.issue
  → TokenSession.issue(...) → TokenSessionRepository.save
  → UserAccount.recordLogin(now) → UserAccountRepository.save
  → AuditTrail.recordLogin → MongoAuditTrailAdapter / JpaAuditTrailAdapter
```

领域对象 `UserAccount` 负责状态机判断（`SEALED` → `ACCOUNT_SEALED`，非 `NORMAL` → `ACCOUNT_DISABLED`），用例只编排端口调用与异常翻译。

### 5.2 角色授予与软删除

```text
RoleController → DddRoleService → RoleManagementUseCase.grantRole
  → requireRole → ensureNoExclusion → checkRelationConstraints(USER_ROLE)
  → RoleGrant.grant/reactivate → RoleGrantRepository.save
  → AuditTrail.recordPermissionChange(GRANT_ROLE, before, after)
```

`deleteRole`：校验 `SUPER_ADMIN`、无 ACTIVE 授权，清理角色权限绑定与互斥，调用 `RoleRepository.delete`（Adapter 软删除并归档编码、释放继承边），记录 `DELETE_ROLE` 审计。

### 5.3 权限判定

```text
PermissionAccessUseCase.permissions(userId, systemCode)  [@Cacheable]
  → UserAccountRepository / RoleGrantRepository
  → RoleHierarchy.activeRoleIds（多继承展开、防环、过滤停用）
  → RolePermissionRepository / PermissionCatalogRepository
  → PermissionResolver（聚合与 allowed_action 覆盖判定）
```

### 5.4 RBAC2 关系约束

`RoleManagementUseCase` 在授予/绑定前调用 `ConstraintChecker`（`service.functional`）求值 `ConstraintEngine`；冲突抛 `UseCaseException(RELATION_CONSTRAINT_VIOLATION, 3012)`。

## 6. 测试与验证

- 领域对象/领域服务：`RoleTest`、`RoleGrantTest`、`OrganizationTest`、`RoleHierarchyTest`、`PermissionResolverTest`；
- 应用用例：`AuthenticationUseCaseTest`、`AccountManagementUseCaseTest`、`RoleManagementUseCaseTest`、`PermissionAccessUseCaseTest`、`OpenApiAuthenticatorTest`；
- 适配与契约：`JpaAdapterTest`、`OopApiSmokeTest`、`ApiParityContractTest`、`DualBackendContractTest`；
- 与结构化后端共享 19 个真实 HTTP 黑盒契约场景，保证同一 API 下行为一致。

## 7. 与结构化后端的差异小结

| 维度 | 结构化 | DDD |
|---|---|---|
| 组织中心 | Service 事务脚本 | 聚合 + 用例 + 端口 |
| 业务规则位置 | Service 方法 | 领域对象 / 领域服务 / 用例编排 |
| 持久化耦合 | Service 直接依赖 JPA Repository | 用例只依赖领域仓储端口，Adapter 实现 |
| 事务边界 | Service 方法级 | 用例类/方法级 |
| 扩展方式 | 修改 Service 流程 | 增加领域行为/用例或替换端口实现 |
| 测试方式 | Service 单测 + 共享契约 | 领域/用例纯单测 + Adapter 集成测试 |

> 可视化图见 `unused_assets/类图_面向对象后端_认证.png`、`unused_assets/类图_面向对象后端_权限决策.png`、`unused_assets/顺序图_面向对象后端_登录.png`、`unused_assets/顺序图_面向对象后端_权限查询.png` 等；结构化/DDD 完整对照见 `结构化与面向对象后端对比.md`。


## 8. 七大设计原则分析

| 设计原则 | DDD 设计中的落地 |
|---|---|
| 单一职责原则（SRP） | 聚合根负责自身不变量（`UserAccount` 状态、`Role` 多继承）、领域服务负责无状态规则（`RoleHierarchy`、`PermissionResolver`）、用例只做编排、Adapter 只做映射 |
| 开闭原则（OCP） | 新增写能力通过扩展用例/领域行为完成；新增持久化或外部依赖通过新增端口实现替换，不改领域对象；约束规则由 `ConstraintRule` 扩展点接入 |
| 里氏替换原则（LSP） | DDD 实现与结构化实现遵循同一 `service.port` 契约，共享 Controller 与 19 个黑盒契约场景；不同仓储/加密/日志 Adapter 可互换而不影响用例 |
| 接口隔离原则（ISP） | 领域仓储端口按聚合拆分（`RoleRepository`、`RoleGrantRepository`、`RolePermissionRepository` 等）；应用端口只暴露必要能力（`PasswordVerifier`、`NameCipher`、`AuditTrail`） |
| 依赖倒置原则（DIP） | `application/domain` 只依赖领域仓储端口与应用端口，不依赖 JPA/Spring Data/基础设施；`JpaRoleRepositoryAdapter`、`MongoAuditTrailAdapter` 等在 `infrastructure` 实现端口，架构测试强制检查 |
| 合成复用原则（CRP） | 复用领域服务 `RoleHierarchy`/`PermissionResolver` 与共享 `service.functional`、`CryptoComponent`、`LogStore`；通过端口组合而非继承实现能力扩展 |
| 迪米特法则（LoD） | 用例只通过仓储端口访问聚合，不直接接触 JPA Entity；Controller 只看到 `service.port` 模型与 VO；聚合之间通过标识引用而非对象图导航 |
