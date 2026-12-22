"""三模型对比 UML 图：同一功能“查询用户在目标系统内的有效权限集合”。

结构化 / DDD / Fullpower 三张顺序图使用同一调用者与同一业务结果，
但在类名、端口/仓储调用、角色继承展开方式与非阻塞模型上体现差异；
同时生成 Fullpower 权限查询类图，并与已有结构化 / DDD 权限决策类图配套使用。

运行：python docs/diagram-src/model_comparison_diagrams.py
"""
from __future__ import annotations

from pathlib import Path

from uml_layout import ClassScene, SeqFlow
from uml_render import class_svg, sequence_svg, svg_to_png

OUT = Path(__file__).resolve().parents[1] / "unused_assets"


def structured_permission_query_sequence():
    s = SeqFlow(
        "三模型对比 · 结构化后端：查询用户有效权限",
        "同一功能：调用方查询 userId 在 systemCode 下的有效前端权限集合。",
        "DecisionService 直接调用 JPA Repository；角色继承在服务内循环展开；结果由 Spring Cache 读缓存。",
    )
    s.lifelines([
        ("client", "caller", "调用方", 230),
        ("controller", "openApiController", "OpenApiController", 300),
        ("decision", "decisionService", "DecisionService", 310),
        ("user_repo", "userRepository", "IamUserRepository", 300),
        ("grant_repo", "userRoleRepository", "IamUserRoleRepository", 330),
        ("role_repo", "roleRepository", "IamRoleRepository", 300),
        ("parent_repo", "roleParentRepository", "IamRoleParentRepository", 340),
        ("binding_repo", "rolePermissionRepository", "IamRolePermissionRepository", 360),
        ("perm_repo", "permissionRepository", "IamPermissionRepository", 320),
    ])
    s.root("client", "controller")
    s.entry("client", "controller", "permissions(userId, systemCode)")
    act = s.begin("controller", "decision", "getUserPermissions(userId, systemCode)")
    s.call("decision", "user_repo", "findById(userId)", "Optional<IamUser>(NORMAL)")
    s.call("decision", "grant_repo", "findByUserIdAndStatus(userId, ACTIVE)",
           "List<IamUserRole>(未过期)")
    with s.fragment("loop", "while 待展开角色集合非空（多继承 BFS）"):
        s.call("decision", "role_repo", "findAllById(roleIds)", "List<IamRole>")
        s.call("decision", "parent_repo", "findByRoleIdIn(validIds)", "List<IamRoleParent>")
    s.call("decision", "binding_repo",
           "findGrantedPermissions(roleIds, systemCode)", "List<GrantedPermissionView>")
    with s.fragment("opt", "[权限集合包含 DATA_VIEW]"):
        s.call("decision", "perm_repo", "findViewPermissionIds(systemCode)", "Set<Long>")
    s.end("decision", "Set<Long> permissionIds")
    s.reply_to("controller", "client", "200 Result<Set<Long>>")
    s.note("decision", 8, 380, ["@Cacheable(\"permissionIds\")", "缓存命中时直接返回，不执行仓储调用"])
    return s.finish()


def ddd_permission_query_sequence():
    s = SeqFlow(
        "三模型对比 · DDD 后端：查询用户有效权限",
        "同一功能：DddDecisionService 适配用例接口，PermissionAccessUseCase 编排领域仓储端口。",
        "计算逻辑抽离为无状态领域服务 PermissionResolver / RoleHierarchy；仓储只负责授权事实读取。",
    )
    s.lifelines([
        ("client", "caller", "调用方", 230),
        ("controller", "openApiController", "OpenApiController", 300),
        ("adapter", "dddDecisionService", "DddDecisionService", 300),
        ("use_case", "permissionAccessUseCase", "PermissionAccessUseCase", 360),
        ("user_repo", "userRepository", "UserAccountRepository", 320),
        ("grant_repo", "roleGrantRepository", "RoleGrantRepository", 320),
        ("role_repo", "roleRepository", "RoleRepository", 280),
        ("binding_repo", "rolePermissionRepository", "RolePermissionRepository", 350),
        ("catalog", "permissionCatalogRepository", "PermissionCatalogRepository", 350),
        ("clock", "clock", "Clock", 190),
        ("resolver", "resolver", "PermissionResolver", 300, True),
        ("hierarchy", "hierarchy", "RoleHierarchy", 280, True),
    ])
    s.root("client", "controller")
    s.entry("client", "controller", "permissions(userId, systemCode)")
    s.begin("controller", "adapter", "getUserPermissions(userId, systemCode)")
    act = s.begin("adapter", "use_case", "permissions(userId, systemCode)")
    s.call("use_case", "user_repo", "findById(userId)", "Optional<UserAccount>")
    s.call("use_case", "grant_repo", "findByUserId(userId)", "List<RoleGrant>")
    s.call("use_case", "role_repo", "findAll()", "List<Role>")
    s.call("use_case", "binding_repo", "findByRoleIds(roleIds)", "List<RolePermissionGrant>")
    s.call("use_case", "catalog", "findFacts(permissionIds)", "List<PermissionFact>")
    s.call("use_case", "clock", "instant()", "Instant now")
    s.begin("use_case", "resolver",
            "resolve(grants, roles, permissionGrants, facts, systemCode, now)")
    s.call("resolver", "hierarchy", "activeRoleIds(directRoleIds, lookup)", "Set<Long>")
    s.end("resolver", "Set<Long> resolved")
    with s.fragment("opt", "[permissionGrants 包含 DATA_VIEW]"):
        s.call("use_case", "catalog", "findViewFacts(systemCode)", "List<PermissionFact>")
    s.end("use_case", "Set<Long> permissionIds")
    s.end("adapter", "Set<Long> permissionIds")
    s.reply_to("controller", "client", "200 Result<Set<Long>>")
    s.note("use_case", 8, 380, ["@Cacheable(\"permissionIds\")", "应用层编排 + 领域服务纯计算分离"])
    return s.finish()


def fullpower_permission_query_sequence():
    s = SeqFlow(
        "三模型对比 · Fullpower 后端：查询用户有效权限",
        "同一功能：GET /api/v1/reactive/permissions?userId=&systemCode=，独立 WebFlux 只读进程。",
        "RouterFunction → Handler → R2DBC 仓储；递归 CTE 一次查询角色继承与权限，全程 Mono/Flux 非阻塞。",
    )
    s.lifelines([
        ("client", "caller", "调用方", 230),
        ("routes", "fullpowerPermissionRoutes", "FullpowerPermissionRoutes", 620),
        ("handler", "fullpowerPermissionHandler", "FullpowerPermissionHandler", 620),
        ("repo", "fullpowerPermissionReadRepository", "FullpowerPermissionReadRepository", 760),
        ("db_client", "databaseClient", "DatabaseClient", 360),
        ("mysql", "mysql", "MySQL 权限事实表", 320),
    ])
    s.root("client", "routes")
    s.entry("client", "routes", "GET /api/v1/reactive/permissions?userId=&systemCode=")
    s.begin("routes", "handler", "handler.permissions(request)")
    act = s.begin("handler", "repo", "findPermissions(userId, systemCode)")
    s.begin("repo", "db_client", "databaseClient.sql(ROLE_TREE + SELECT ...)")
    s.begin("db_client", "mysql",
            "递归 CTE：iam_user_role → iam_role_parent → iam_role_permission → iam_permission → iam_system")
    s.end("mysql", "Flux<Row>(permission_id, permission_code, permission_name)")
    s.end("db_client", "Flux<Row>")
    s.end("repo", "Flux<PermissionView>")
    s.end("handler", "Mono<ServerResponse>(collectList + flatMap)")
    s.reply_to("routes", "client", "200 JSON {userId, systemCode, permissions}")
    s.note("handler", 8, 420,
           ["参数非法：400 {message}", "Rx/Reactor 非阻塞; 不使用 JPA/Spring Cache 写入"])
    return s.finish()


def fullpower_permission_class():
    d = ClassScene(
        "Fullpower 满血模型 · 权限查询类图",
        "以 FullpowerPermissionHandler 为中心：函数式路由在上方，R2DBC 只读仓储与非阻塞查询在下方。",
        "Fullpower 与 structured/ddd 独立成包：不依赖 JPA、不写事务；仓储持有 DatabaseClient，返回 Flux<PermissionView>(permissionId, permissionCode, permissionName)。",
        min_width=1900,
    )
    d.service(
        "handler", "FullpowerPermissionHandler",
        ["- readRepository: FullpowerPermissionReadRepository"],
        ["+ permissions(ServerRequest): Mono<ServerResponse>",
         "+ check(ServerRequest): Mono<ServerResponse>",
         "+ roleCodes(ServerRequest): Mono<ServerResponse>",
         "- badRequest(String): Mono<ServerResponse>",
         "- parseLong(String): Long"],
        "«handler»", "service",
    )
    d.node(
        "routes", "FullpowerPermissionRoutes",
        [],
        ["+ highFrequencyPermissionRoutes(FullpowerPermissionHandler): RouterFunction<ServerResponse>"],
        "top", "«configuration»", "caller", "service", "handler",
    )
    d.node(
        "repo", "FullpowerPermissionReadRepository",
        ["- databaseClient: DatabaseClient"],
        ["+ findPermissions(Long, String): Flux<PermissionView>",
         "+ hasPermission(Long, String, String): Mono<Boolean>",
         "+ findRoleCodes(Long): Flux<String>"],
        "right", "«repository»", "infra", "node", "readRepository",
    )
    return d.build()


PAGES = (
    ("三模型对比_顺序图_结构化_权限查询", structured_permission_query_sequence),
    ("三模型对比_顺序图_DDD_权限查询", ddd_permission_query_sequence),
    ("三模型对比_顺序图_Fullpower_权限查询", fullpower_permission_query_sequence),
)


def main() -> None:
    for stem, builder in PAGES:
        seq = builder()
        svg_path = OUT / f"{stem}.svg"
        png_path = OUT / f"{stem}.png"
        svg_path.write_text(sequence_svg(seq), encoding="utf-8")
        if not svg_to_png(svg_path, png_path):
            raise SystemExit(f"PNG 渲染失败: {stem}")
        print(f"generated {stem}.svg / .png")
    stem = "三模型对比_类图_Fullpower_权限查询"
    diagram = fullpower_permission_class()
    svg_path = OUT / f"{stem}.svg"
    png_path = OUT / f"{stem}.png"
    svg_path.write_text(class_svg(diagram), encoding="utf-8")
    if not svg_to_png(svg_path, png_path):
        raise SystemExit(f"PNG 渲染失败: {stem}")
    print(f"generated {stem}.svg / .png")


if __name__ == "__main__":
    main()
