# PolyAuth 双实现迁移状态

同一 Spring Boot 应用通过 `app.backend-strategy=structured|ddd` 选择 Service 实现。

| 能力 | structured | ddd | 共享 HTTP 契约 |
| --- | --- | --- | --- |
| 本地登录、JWT、登出 | 完整 | 已实现 | 已覆盖 |
| 角色创建/查询/更新 | 完整 | 已实现 | 已覆盖 |
| 角色继承成环 | 已实现 | 已实现 | 已覆盖 |
| 用户角色授予/撤销/有效期 | 完整 | 已实现 | 过期边界已覆盖 |
| 角色权限绑定与继承解析 | 完整 | 已实现 | 解析单测已覆盖 |
| API 登记、目录读取与默认拒绝 | 完整 | 已实现 | 目录读取场景已覆盖 |
| 角色互斥 / 软删除 | 完整 | 已实现 | 单元规则与共享契约已覆盖 |
| RBAC2 关系约束（基数 / 互斥 / 共现） | 完整 | 已实现 | 约束引擎与双后端用例已覆盖 |
| BCrypt / AES / HMAC 签名 | 完整 | 已实现 | 单测与启动补签已覆盖 |
| MongoDB 审计日志 | 完整（LogStore） | 完整（AuditTrail/外部审计适配器） | 生产默认 mongodb，jpa 本地回退 |
| Redis 读缓存（Spring Cache） | 完整（DecisionService） | 完整（PermissionAccessUseCase） | 生产 CACHE_TYPE=redis |
| WebFlux + R2DBC 高频只读 API | 不适用（需求限定满血模型） | 已实现（service/ddd/reactive） | ReactivePermissionHandlerTest |
| 组织管理 | 完整 | 已实现 | 组织树 HTTP 场景已覆盖 |
| 系统/权限树管理 | 完整 | 已实现 | 列表 HTTP 场景已覆盖 |
| 统一身份完整 8 接口 | 完整 | 已实现 | `/auth/me` 场景已覆盖 |
| 审计查询/导出 | 完整 | 已实现 | 日志分页场景已覆盖 |

`ApiParityContractTest` 校验两套实现覆盖相同的 53 个功能权限端点。共享黑盒契约测试共 19 个场景；
发布前仍需分别以两种策略启动后端并完成真实 MySQL 联调。

两种实现共享 `api` 层、`service.port` 接口、同一份 SQL 基线、外部 API 语义与黑盒场景；
差异只存在于 `service.structured` 与 `service.ddd` 内部。

## 验证命令

```powershell
cd backend
.\mvnw.cmd clean test
.\run-dual-contracts.ps1
```

第二条命令要求分别以 `structured` 与 `ddd` 启动后端，并使用相同 schema/seed 初始化 `iam_platform`。
