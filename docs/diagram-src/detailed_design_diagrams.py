"""Generate the detailed-design UML figures (class + method-level sequence).

Source of truth is the current `backend` code (primarily the OOP `service.ddd`
implementation; the structured implementation shares the same contracts).
Outputs SVG + PNG into `docs/` with the `详设_` prefix so the detailed design
document can embed them.

Usage::

    cd docs/diagram-src
    python detailed_design_diagrams.py
"""
from __future__ import annotations

from pathlib import Path

from build_drawio_uml import ClassDiagram, DrawioSequence
from uml_render import class_svg, sequence_svg, svg_to_png

OUT = Path(__file__).resolve().parents[1] / "unused_assets"


# ---------------------------------------------------------------------------
# class diagram helpers
# ---------------------------------------------------------------------------

def _box(d, key, x, y, w, name, attrs, ops, stereotype=None, role="class"):
    return d.add_box(key, x, y, w, name, attrs, ops, stereotype, role)


def _anchor(box, side):
    x, y, w, h = box.rect
    return {
        "top": (x + w / 2, y),
        "bottom": (x + w / 2, y + h),
        "left": (x, y + h / 2),
        "right": (x + w, y + h / 2),
        "tl": (x, y),
        "tr": (x + w, y),
        "bl": (x, y + h),
        "br": (x + w, y + h),
    }[side]


def _edge(d, source, target, role, source_side="right", target_side="left",
          kind="association", label_dx=0, label_dy=-12):
    start = _anchor(source, source_side)
    end = _anchor(target, target_side)
    mid = ((start[0] + end[0]) / 2 + label_dx, (start[1] + end[1]) / 2 + label_dy)
    if kind == "association":
        d.association([start, end], role, mid, source.box_id, target.box_id)
    elif kind == "implementation":
        d.edges.append({
            "points": [start, end], "kind": "implementation",
            "source": source.box_id, "target": target.box_id,
        })
    else:
        d.dependency([start, end], source.box_id, target.box_id)


def _canvas(title, subtitle, width=2300, height=1720):
    return ClassDiagram(width, height, title, subtitle)


def _grid(d, center, top, left, right, bottom, roles=None, kinds=None):
    """Wire a centre service box to seven surrounding boxes.

    ``top``/``bottom`` are three-item lists, ``left``/``right`` single items.
    ``roles`` names the five associations; ``kinds`` may mark a bottom edge as
    a dependency instead of a field association.
    """
    roles = roles or ("left", "right", "bottom0", "bottom1", "bottom2")
    kinds = kinds or ("association",) * 5
    _edge(d, top[0], center, "«use»", "bottom", "tl", "dependency")
    if len(top) > 1:
        _edge(d, center, top[1], "«use»", "tl", "bottom", "dependency")
    if len(top) > 2:
        _edge(d, center, top[2], "«use»", "tr", "bl", "dependency")
    _edge(d, center, left, roles[0], "left", "right", kinds[0])
    _edge(d, center, right, roles[1], "right", "left", kinds[1])
    bottom_sides = (("bl", "tr"), ("bottom", "top"), ("br", "tl"))
    for index, box in enumerate(bottom[:3]):
        _edge(d, center, box, roles[2 + index],
              bottom_sides[index][0], bottom_sides[index][1], kinds[2 + index])


# ---------------------------------------------------------------------------
# M01 authentication class diagram
# ---------------------------------------------------------------------------

def class_auth():
    d = _canvas(
        "图 2-1  M01 统一认证核心类图",
        "以 AuthenticationUseCase 为中心；控制器与端口适配器在上方，领域对象与仓储在下部。",
    )
    c = _box(d, "uc", 850, 620, 600, "AuthenticationUseCase",
             ["- userRepository: UserAccountRepository",
              "- tokenRepository: TokenSessionRepository",
              "- passwordVerifier: PasswordVerifier",
              "- nameCipher: NameCipher",
              "- tokenSecretHasher: TokenSecretHasher",
              "- tokenIssuer: AccessTokenIssuer",
              "- accountCrypto: AccountCrypto",
              "- auditTrail: AuditTrail",
              "- clock: Clock"],
             ["+ login(LoginCommand): LoginResult",
              "+ authenticate(String): AuthenticatedPrincipal",
              "+ logout(String): void",
              "+ validate(String): boolean",
              "+ changePassword(Long, String, String): void"],
             "«application service»", "service")
    t1 = _box(d, "ctl", 100, 110, 520, "IdentityAuthController",
              ["- authService: AuthUseCase"],
              ["+ login(LoginRequest, HttpServletRequest): LoginResponse",
               "+ logout(String): void",
               "+ currentUser(Long, String): IdentityCurrentUserVO"],
              "«controller»", "caller")
    t2 = _box(d, "user", 890, 110, 520, "UserAccount",
              ["- id: Long", "- userNo: String", "- passwordHash: String",
               "- nameEnc: String", "- orgId: Long", "- status: AccountStatus"],
              ["+ canAuthenticate(): boolean",
               "+ recordLogin(LocalDateTime): UserAccount",
               "+ changePassword(String, Long, LocalDateTime): UserAccount"],
              "«domain entity»", "domain")
    t3 = _box(d, "token", 1680, 110, 520, "TokenSession",
              ["- tokenId: String", "- userId: Long", "- systemCode: String",
               "- tokenHash: String", "- expireAt: Instant", "- revoked: boolean"],
              ["+ issue(String, Long, String, String, Instant, Instant, String): TokenSession", "+ revoke(Instant): TokenSession",
               "+ isActive(Instant): boolean"],
              "«domain entity»", "domain")
    l = _box(d, "urepo", 100, 640, 520, "UserAccountRepository",
             [], ["+ findById(Long): Optional<UserAccount>",
                  "+ findByUserNo(String): Optional<UserAccount>",
                  "+ save(UserAccount): UserAccount"],
             "«interface · domain port»", "interface")
    r = _box(d, "trepo", 1680, 640, 520, "TokenSessionRepository",
             [], ["+ findByTokenHash(String): Optional<TokenSession>",
                  "+ save(TokenSession): TokenSession",
                  "+ revokeAllForUser(Long, Instant): void"],
             "«interface · domain port»", "interface")
    b1 = _box(d, "pwd", 100, 1210, 520, "PasswordVerifier",
              [], ["+ verify(String, String): boolean"],
              "«interface»", "interface")
    b2 = _box(d, "issuer", 890, 1210, 520, "AccessTokenIssuer",
              [], ["+ issue(String, List<String>): IssuedToken",
                   "+ read(String): AccessTokenClaims"],
              "«interface»", "interface")
    _grid(d, c, [t1, t2, t3], l, r, [b1, b2],
          ("userRepository", "tokenRepository", "passwordVerifier",
           "tokenIssuer"))
    d.footer = (
        "本图仅展示核心类；AuditTrail、NameCipher、TokenSecretHasher、AccountCrypto、Clock 及 "
        "LoginCommand/LoginResult/AuthenticatedPrincipal 见类说明表，不画入图中。"
        "所有属性配套标准 get 访问器，不再逐个列出。"
    )
    return d


# ---------------------------------------------------------------------------
# M02 account class diagram
# ---------------------------------------------------------------------------

def class_account():
    d = _canvas(
        "图 2-4  M02 账号管理核心类图",
        "以 AccountManagementUseCase 为中心；账号聚合负责状态迁移，仓储与端口由领域层定义。",
    )
    c = _box(d, "uc", 850, 620, 620, "AccountManagementUseCase",
             ["- userRepository: UserAccountRepository",
              "- organizationRepository: OrganizationRepository",
              "- roleGrantRepository: RoleGrantRepository",
              "- tokenRepository: TokenSessionRepository",
              "- crypto: AccountCrypto",
              "- auditTrail: AuditTrail",
              "- clock: Clock"],
             ["+ create(String, String, String, String, Long, String): UserAccount",
              "+ page(int, int, Long, String): DomainPage<UserAccount>",
              "+ changeStatus(Long, String, String, Long): UserAccount",
              "+ transfer(Long, Long, String, Long): UserAccount",
              "+ toView(UserAccount): UserVO"],
             "«application service»", "service")
    t1 = _box(d, "ctl", 100, 110, 520, "UserController",
              ["- accountService: AccountUseCase"],
              ["+ create(String, String, String, String, Long, String): Result<UserVO>",
               "+ changeStatus(Long, String, String): Result<UserVO>",
               "+ transfer(Long, TransferUserDTO): Result<UserVO>"],
              "«controller»", "caller")
    t2 = _box(d, "user", 890, 110, 520, "UserAccount",
              ["- id: Long", "- userNo: String", "- orgId: Long",
               "- post: String", "- status: AccountStatus",
               "- leaveTime: LocalDateTime", "- version: Long"],
              ["+ changeStatus(AccountStatus, Long, LocalDateTime): UserAccount",
               "+ transferTo(Long, String, Long, LocalDateTime): UserAccount",
               "+ canAuthenticate(): boolean"],
              "«domain entity»", "domain")
    t3 = _box(d, "audit", 1680, 110, 520, "AuditTrail",
              [], ["+ recordPermissionChange(Long, String, String, Object, Object): void"],
              "«interface»", "interface")
    l = _box(d, "urepo", 100, 640, 520, "UserAccountRepository",
             [], ["+ findById(Long): Optional<UserAccount>",
                  "+ findByUserNo(String): Optional<UserAccount>",
                  "+ findPage(int, int, Long, String): DomainPage<UserAccount>",
                  "+ save(UserAccount): UserAccount"],
             "«interface»", "interface")
    r = _box(d, "orepo", 1680, 640, 520, "OrganizationRepository",
             [], ["+ findById(Long): Optional<Organization>",
                  "+ save(Organization): Organization"],
             "«interface»", "interface")
    b1 = _box(d, "grepo", 100, 1210, 520, "RoleGrantRepository",
              [], ["+ findByUserId(Long): List<RoleGrant>",
                   "+ save(RoleGrant): RoleGrant"],
              "«interface»", "interface")
    b2 = _box(d, "trepo", 890, 1210, 520, "TokenSessionRepository",
              [], ["+ revokeAllForUser(Long, Instant): void"],
              "«interface»", "interface")
    _grid(d, c, [t1, t2, t3], l, r, [b1, b2],
          ("userRepository", "organizationRepository", "roleGrantRepository",
           "tokenRepository"))
    d.footer = (
        "本图仅展示核心类；AccountCrypto、Organization 作为 create/transfer 的校验对象参与方法签名，"
        "UserVO、SensitiveUserVO 为返回 DTO，见类说明表。"
    )
    return d


# ---------------------------------------------------------------------------
# M04 role class diagram
# ---------------------------------------------------------------------------

def class_role():
    d = _canvas(
        "图 2-7  M04 角色与授权核心类图",
        "以 RoleManagementUseCase 为中心；Role/RoleGrant 承担状态迁移，四个仓储提供授权事实。",
    )
    c = _box(d, "uc", 850, 620, 640, "RoleManagementUseCase",
             ["- roleRepository: RoleRepository",
              "- userRepository: UserAccountRepository",
              "- roleGrantRepository: RoleGrantRepository",
              "- rolePermissionRepository: RolePermissionRepository",
              "- permissionCatalogRepository: PermissionCatalogRepository",
              "- roleExclusionRepository: RoleExclusionRepository",
              "- permissionAccessUseCase: PermissionAccessUseCase",
              "- auditTrail: AuditTrail",
              "- clock: Clock"],
             ["+ createRole(CreateRoleCommand): Role",
              "+ updateRole(UpdateRoleCommand): Role",
              "+ grantRole(GrantRoleCommand): RoleGrant",
              "+ revokeRole(Long, Long, Long): void",
              "+ bindPermissions(Long, List<Long>, String, Long): void",
              "+ unbindPermissions(Long, List<Long>, Long): void",
              "+ userAssignments(Long): List<RoleGrant>",
              "+ roleAssignments(Long): List<RoleGrant>",
              "+ bindExclusion(Long, Long, Long): void"],
             "«application service»", "service")
    t1 = _box(d, "role", 100, 110, 520, "Role",
              ["- id: Long", "- roleCode: String", "- roleName: String",
               "- roleType: RoleType", "- parentIds: List<Long>",
               "- status: RoleStatus", "- version: Long"],
              ["+ create(String, String, RoleType, String): Role", "+ update(String, String, RoleStatus, List<Long>, Long): void",
               "+ isActive(): boolean"],
              "«domain entity»", "domain")
    t2 = _box(d, "grant", 890, 110, 520, "RoleGrant",
              ["- id: Long", "- userId: Long", "- roleId: Long",
               "- effectiveTime: Instant", "- expireTime: Instant",
               "- status: RoleGrantStatus"],
              ["+ grant(Long, Long, Instant, Instant, Long, String, Instant): RoleGrant", "+ reactivate(Instant, Instant, Long, String, Instant): RoleGrant",
               "+ revoke(Instant): void", "+ isEffective(Instant): boolean"],
              "«domain entity»", "domain")
    t3 = _box(d, "rpg", 1680, 110, 520, "RolePermissionGrant",
              ["- roleId: Long", "- permissionId: Long",
               "- allowedAction: OperationAction", "- createdBy: Long"],
              ["+ covers(OperationAction): boolean"],
              "«domain value»", "domain")
    l = _box(d, "rrepo", 100, 640, 520, "RoleRepository",
             [], ["+ findById(Long): Optional<Role>",
                  "+ findAll(): List<Role>", "+ save(Role): Role"],
             "«interface»", "interface")
    r = _box(d, "grepo", 1680, 640, 520, "RoleGrantRepository",
             [], ["+ findByUserId(Long): List<RoleGrant>",
                  "+ findByUserIdAndRoleId(Long, Long): Optional<RoleGrant>",
                  "+ save(RoleGrant): RoleGrant"],
             "«interface»", "interface")
    b1 = _box(d, "rprepo", 100, 1210, 520, "RolePermissionRepository",
              [], ["+ findByRoleId(Long): List<RolePermissionGrant>",
                   "+ bind(Long, Long, OperationAction, Long): void",
                   "+ unbind(Long, Long): void"],
              "«interface»", "interface")
    b2 = _box(d, "pcatrepo", 890, 1210, 520, "PermissionCatalogRepository",
              [], ["+ findFacts(Collection<Long>): List<PermissionFact>",
                   "+ findViewFacts(String): List<PermissionFact>"],
              "«interface»", "interface")
    _grid(d, c, [t1, t2, t3], l, r, [b1, b2],
          ("roleRepository", "roleGrantRepository", "rolePermissionRepository",
           "permissionCatalogRepository"))
    d.footer = (
        "本图仅展示核心类；AuditTrail、UserAccount、RoleExclusion、RoleExclusionRepository、"
        "BusinessLockExecutor 与 PermissionAccessUseCase 见类说明表。"
    )
    return d


# ---------------------------------------------------------------------------
# M07 decision class diagram
# ---------------------------------------------------------------------------

def class_decision():
    d = _canvas(
        "图 2-10  M07 鉴权决策核心类图",
        "以 PermissionAccessUseCase 为中心；OperationAccessUseCase 负责 API 入口，纯函数领域服务负责规则计算。",
    )
    c = _box(d, "uc", 850, 620, 620, "PermissionAccessUseCase",
             ["- userRepository: UserAccountRepository",
              "- roleGrantRepository: RoleGrantRepository",
              "- roleRepository: RoleRepository",
              "- rolePermissionRepository: RolePermissionRepository",
              "- permissionCatalogRepository: PermissionCatalogRepository",
              "- clock: Clock"],
             ["+ permissions(Long, String): Set<Long>",
              "+ hasPermission(Long, String, Long): boolean",
              "+ roleCodes(Long): Set<String>"],
             "«application service»", "service")
    t1 = _box(d, "op", 100, 110, 560, "OperationAccessUseCase",
              ["- operationCatalogRepository: OperationCatalogRepository",
               "- permissionAccessUseCase: PermissionAccessUseCase"],
              ["+ requireRequest(Long, String, String): void",
               "+ operationAllowed(Long, String, String): boolean"],
              "«application service»", "caller")
    t2 = _box(d, "user", 890, 110, 520, "UserAccount",
              ["- id: Long", "- userNo: String", "- status: AccountStatus",
               "- deleted: boolean"],
              ["+ canAuthenticate(): boolean"],
              "«domain entity»", "domain")
    t3 = _box(d, "grant", 1680, 110, 520, "RoleGrant",
              ["- userId: Long", "- roleId: Long",
               "- effectiveTime: Instant", "- expireTime: Instant",
               "- status: RoleGrantStatus"],
              ["+ isEffective(Instant): boolean"],
              "«domain entity»", "domain")
    l = _box(d, "urepo", 100, 640, 520, "UserAccountRepository",
             [], ["+ findById(Long): Optional<UserAccount>"],
             "«interface»", "interface")
    r = _box(d, "grepo", 1680, 640, 520, "RoleGrantRepository",
             [], ["+ findByUserId(Long): List<RoleGrant>"],
             "«interface»", "interface")
    b2 = _box(d, "pcatrepo", 890, 1210, 520, "PermissionCatalogRepository",
              [], ["+ findFacts(Collection<Long>): List<PermissionFact>",
                   "+ findViewFacts(String): List<PermissionFact>"],
              "«interface»", "interface")
    b3 = _box(d, "resolver", 1680, 1210, 520, "PermissionResolver",
              [], ["+ resolve(List<RoleGrant>, Map<Long,Role>, List<RolePermissionGrant>, List<PermissionFact>, String, Instant): Set<Long>"],
              "«MetaClass · domain service»", "domain")
    _grid(d, c, [t1, t2, t3], l, r, [b2, b3],
          ("userRepository", "roleGrantRepository",
           "permissionCatalogRepository", "resolve"),
          ("association", "association", "association", "dependency"))
    d.footer = (
        "本图仅展示核心类；RoleRepository、RolePermissionRepository、RoleHierarchy、PermissionFact、"
        "OperationCatalogRepository 见类说明表。PermissionResolver 与 RoleHierarchy "
        "为无状态静态领域服务。"
    )
    return d


# ---------------------------------------------------------------------------
# non-core class diagrams
# ---------------------------------------------------------------------------

def class_org():
    d = _canvas(
        "图 2-13  M03 组织机构核心类图",
        "以 OrganizationUseCase 为中心；Organization 自身维护 ancestors 路径与移动规则。",
    )
    c = _box(d, "uc", 850, 620, 620, "OrganizationUseCase",
             ["- repository: OrganizationRepository",
              "- auditTrail: AuditTrail"],
             ["+ create(String, String, OrganizationType, Integer, Long, Integer, Long): Organization", "+ update(String, Integer, Long, OrganizationStatus, Long): Organization",
              "+ tree(Long): List<Organization>",
              "+ move(Long, Long, Long): Organization",
              "+ children(Long): List<Organization>"],
             "«application service»", "service")
    t1 = _box(d, "ctl", 100, 110, 520, "OrganizationController",
              ["- organizationService: OrganizationUseCase"],
              ["+ create(String, String, OrganizationType, Integer, Long, Integer): Result<OrganizationVO>",
               "+ move(Long, Long): Result<OrganizationVO>",
               "+ tree(Long): Result<List<OrganizationVO>>"],
              "«controller»", "caller")
    t2 = _box(d, "org", 890, 110, 520, "Organization",
              ["- id: Long", "- parentId: Long", "- ancestors: String",
               "- orgCode: String", "- orgType: OrganizationType",
               "- status: OrganizationStatus"],
              ["+ reparent(Organization, Long, LocalDateTime): Organization",
               "+ withAncestors(String, Long, LocalDateTime): Organization",
               "+ contains(Long): boolean", "+ selfPath(): String"],
              "«domain entity»", "domain")
    t3 = _box(d, "audit", 1680, 110, 520, "AuditTrail",
              [], ["+ recordPermissionChange(Long, String, String, Object, Object): void"],
              "«interface»", "interface")
    l = _box(d, "repo", 100, 640, 520, "OrganizationRepository",
             [], ["+ findById(Long): Optional<Organization>",
                  "+ findByCode(String): Optional<Organization>",
                  "+ findByAncestorsPrefix(String): List<Organization>",
                  "+ saveAll(List<Organization>): List<Organization>"],
             "«interface»", "interface")
    r = _box(d, "type", 1680, 640, 420, "OrganizationType",
             ["- HQ", "- BRANCH", "- DEPT", "- PROJECT"],
             ["+ fromCode(String): OrganizationType", "+ level(): int"],
             "«enumeration»", "enum")
    b1 = _box(d, "status", 890, 1210, 420, "OrganizationStatus",
              ["- ACTIVE", "- DISABLED"], ["+ valueOf(String): OrganizationStatus"],
              "«enumeration»", "enum")
    d.association([_anchor(t1, "bottom"), _anchor(c, "tl")], "«use»",
                  (740, 520), "ctl", "uc")
    d.dependency([_anchor(c, "top"), _anchor(t2, "bottom")], "uc", "org")
    d.dependency([_anchor(c, "tr"), _anchor(t3, "bl")], "uc", "audit")
    _edge(d, c, l, "repository", "left", "right")
    _edge(d, c, r, "«uses»", "right", "left")
    _edge(d, c, b1, "«uses»", "bottom", "top")
    d.footer = (
        "本图仅展示核心类；OrganizationVO、OrganizationDetailVO 为接口返回 DTO，"
        "不参与领域关系。"
    )
    return d


def class_permission():
    d = _canvas(
        "图 2-15  M05 权限目录核心类图",
        "以 PermissionCatalogUseCase 为中心；系统、前端权限与后端 API 分别由独立用例维护。",
    )
    c = _box(d, "uc", 850, 620, 620, "PermissionCatalogUseCase",
             ["- permissionRepository: PermissionAdministrationRepository",
              "- apiRepository: ApiAdministrationRepository",
              "- systemRepository: SystemRepository"],
             ["+ create(Long, Long, String, String, String, String, OperationAction, Integer): PermissionNode",
              "+ list(Long): List<PermissionNode>",
              "+ bindApi(Long, Long): ApiEndpoint",
              "+ unbindApi(Long, Long): void"],
             "«application service»", "service")
    t1 = _box(d, "sysuc", 100, 110, 540, "SystemManagementUseCase",
              ["- repository: SystemRepository"],
              ["+ register(String, String, String): BusinessSystem",
               "+ list(): List<BusinessSystem>"],
              "«application service»", "caller")
    t2 = _box(d, "apiuc", 890, 110, 540, "ApiCatalogUseCase",
              ["- apiRepository: ApiAdministrationRepository",
               "- systemRepository: SystemRepository"],
              ["+ register(Long, String, String, String, String): ApiEndpoint", "+ list(Long): List<ApiEndpoint>"],
              "«application service»", "caller")
    t3 = _box(d, "perm", 1680, 110, 520, "PermissionNode",
              ["- id: Long", "- systemId: Long", "- parentId: Long",
               "- permissionCode: String", "- permissionType: String",
               "- action: OperationAction", "- status: String"],
              ["+ create(Long, Long, String, String, String, String, OperationAction, Integer): PermissionNode", "+ isActive(): boolean"],
              "«domain entity»", "domain")
    l = _box(d, "prepo", 100, 640, 540, "PermissionAdministrationRepository",
             [], ["+ findBySystemAndCode(Long, String): Optional<PermissionNode>",
                  "+ findBySystem(Long): List<PermissionNode>",
                  "+ save(PermissionNode): PermissionNode"],
             "«interface»", "interface")
    r = _box(d, "arepo", 1680, 640, 520, "ApiAdministrationRepository",
             [], ["+ findById(Long): Optional<ApiEndpoint>",
                  "+ findByPathAndMethod(String, String): Optional<ApiEndpoint>",
                  "+ findByPermission(Long): List<ApiEndpoint>"],
             "«interface»", "interface")
    b1 = _box(d, "srepo", 100, 1210, 540, "SystemRepository",
              [], ["+ findById(Long): Optional<BusinessSystem>",
                   "+ findByCode(String): Optional<BusinessSystem>"],
              "«interface»", "interface")
    b2 = _box(d, "api", 890, 1210, 520, "ApiEndpoint",
              ["- id: Long", "- systemId: Long", "- permissionId: Long",
               "- apiCode: String", "- apiPath: String", "- httpMethod: String"],
              ["+ mapPermission(Long, LocalDateTime): ApiEndpoint"],
              "«domain entity»", "domain")
    d.association([_anchor(t1, "bottom"), _anchor(c, "tl")], "«use»",
                  (700, 520), "sysuc", "uc")
    d.association([_anchor(t2, "bottom"), _anchor(c, "top")], "«use»",
                  (1140, 500), "apiuc", "uc")
    d.association([_anchor(t3, "bottom"), _anchor(c, "tr")], "«use»",
                  (1700, 520), "perm", "uc")
    _edge(d, c, l, "permissionRepository", "left", "right")
    _edge(d, c, r, "apiRepository", "right", "left")
    _edge(d, c, b1, "systemRepository", "bl", "tr")
    _edge(d, c, b2, "«returns»", "bottom", "top", "dependency")
    d.footer = (
        "本图仅展示核心类；BusinessSystem、PermissionVO、ApiVO 及 PermissionCatalogRepository "
        "读模型见类说明表。"
    )
    return d


def class_audit():
    d = _canvas(
        "图 2-17  M08 审计日志核心类图",
        "以 AuditQueryUseCase 为中心；写入走 AuditTrail，查询走只读仓储，日志实体只追加。",
    )
    c = _box(d, "uc", 850, 620, 620, "AuditQueryUseCase",
             ["- repository: AuditQueryRepository"],
             ["+ page(AuditQuery, int, int): DomainPage<AuditEntry>",
              "+ export(AuditQuery): List<AuditEntry>",
              "+ csv(List<AuditEntry>): String"],
             "«application service»", "service")
    t1 = _box(d, "ctl", 100, 110, 520, "LogController",
              ["- logService: LogUseCase"],
              ["+ page(AuditQuery, int, int): Result<PageResult<LogVO>>",
               "+ export(AuditQuery): ResponseEntity<byte[]>"],
              "«controller»", "caller")
    t2 = _box(d, "trail", 890, 110, 520, "AuditTrail",
              [], ["+ recordLogin(Long, String, String, boolean, String, String, String): void",
                   "+ recordPermissionChange(Long, String, String, Object, Object): void"],
              "«interface»", "interface")
    t3 = _box(d, "logsvc", 1680, 110, 520, "LogService",
              ["- logRepository: IamLogRepository"],
              ["+ record(Long, String, String, String, String, String, String, boolean, String, String): void",
               "+ recordPermissionChange(Long, String, String, Object, Object): void",
               "+ queryLogs(Pageable, Long, String, String, String, String, Integer, LocalDateTime, LocalDateTime): Page<IamLog>"],
              "«structured service»", "infra")
    l = _box(d, "qrepo", 100, 640, 520, "AuditQueryRepository",
             [], ["+ findPage(AuditQuery, int, int): DomainPage<AuditEntry>",
                  "+ findForExport(AuditQuery, int): List<AuditEntry>"],
             "«interface»", "interface")
    r = _box(d, "query", 1680, 640, 520, "AuditQuery",
             ["- userId: Long", "- systemCode: String", "- logType: String",
              "- username: String", "- action: String", "- success: Integer",
              "- startTime/endTime: LocalDateTime"],
             [], "«value object»", "domain")
    b1 = _box(d, "entry", 890, 1210, 520, "AuditEntry",
              ["- logId: Long", "- logType: String", "- userId: Long",
               "- action: String", "- beforeSnapshot: String",
               "- afterSnapshot: String", "- requestId: String"],
              [], "«read model»", "domain")
    b2 = _box(d, "extrepo", 100, 1210, 520, "ExternalAuditLogRepository",
              [], ["+ append(ExternalAuditRecord): void"],
              "«interface»", "interface")
    d.association([_anchor(t1, "bottom"), _anchor(c, "tl")], "«use»",
                  (690, 520), "ctl", "uc")
    d.association([_anchor(t2, "bottom"), _anchor(c, "top")], "«writes»",
                  (1130, 500), "trail", "uc")
    d.association([_anchor(t3, "bottom"), _anchor(c, "tr")], "«parallel»",
                  (1700, 520), "logsvc", "uc")
    _edge(d, c, l, "repository", "left", "right")
    _edge(d, c, r, "query", "right", "left", "dependency")
    _edge(d, c, b1, "«returns»", "bottom", "top", "dependency")
    _edge(d, c, b2, "«dual backend»", "bl", "tr")
    d.footer = (
        "本图仅展示核心类；IamLog、LogVO、PageResult 见类说明表。"
        "AuditQueryRepository 的两种实现分别由 JPA 与结构化日志仓储适配。"
    )
    return d


def class_crypto():
    d = _canvas(
        "图 2-19  M09 安全与加解密核心类图",
        "以 CryptoComponent 为中心；应用层只依赖 AccountCrypto/PasswordVerifier 端口，适配器委托底层密码学实现。",
    )
    c = _box(d, "crypto", 850, 620, 620, "CryptoComponent",
             ["- aesKey: String", "- hmacKey: String",
              "- nameMaskRule: String", "- phoneMaskRule: String"],
             ["+ encrypt(String): String", "+ decrypt(String): String",
              "+ hash(String): String", "+ hmacHex(String, String): String",
              "+ hashPassword(String): String",
              "+ verifyPassword(String, String): boolean",
              "+ maskName(String): String", "+ maskPhone(String): String"],
             "«infrastructure component»", "infra")
    t1 = _box(d, "authuc", 100, 110, 520, "AuthenticationUseCase",
              ["- passwordVerifier: PasswordVerifier",
               "- nameCipher: NameCipher",
               "- accountCrypto: AccountCrypto"],
              ["+ login(LoginCommand): LoginResult"],
              "«application service»", "caller")
    t2 = _box(d, "accuc", 890, 110, 520, "AccountManagementUseCase",
              ["- crypto: AccountCrypto"],
              ["+ create(String, String, String, String, Long, String): UserAccount"],
              "«application service»", "caller")
    l = _box(d, "aes", 100, 640, 520, "AesNameCipher",
             [], ["+ encrypt(String): String", "+ decrypt(String): String"],
             "«adapter · implements AccountCrypto, NameCipher»", "infra")
    r = _box(d, "pbkdf2", 1680, 640, 520, "Pbkdf2PasswordVerifier",
             [], ["+ verify(String, String): boolean"],
             "«adapter · implements PasswordVerifier»", "infra")
    b1 = _box(d, "acctport", 100, 1210, 520, "AccountCrypto",
              [], ["+ encrypt(String): String", "+ decrypt(String): String", "+ hash(String): String",
                   "+ hashPassword(String): String"],
              "«interface · port»", "interface")
    b2 = _box(d, "hmac", 890, 1210, 520, "HmacTokenSecretHasher",
              [], ["+ hash(String): String"],
              "«adapter · implements TokenSecretHasher»", "infra")
    b3 = _box(d, "pwdport", 1680, 1210, 520, "PasswordVerifier",
              [], ["+ verify(String, String): boolean"],
              "«interface · port»", "interface")
    _edge(d, t1, c, "«uses»", "bottom", "tl", "dependency")
    _edge(d, t2, c, "«uses»", "bottom", "top", "dependency")
    _edge(d, l, c, "«delegates»", "right", "left", "dependency")
    _edge(d, r, c, "«delegates»", "left", "right", "dependency")
    _edge(d, b2, c, "«delegates»", "top", "bottom", "dependency")
    _edge(d, l, b1, "«implements»", "bottom", "top", "implementation")
    _edge(d, r, b3, "«implements»", "bottom", "top", "implementation")
    d.footer = (
        "本图仅展示核心类；NameCipher、TokenSecretHasher 端口与密文格式、"
        "密钥版本策略见类说明表。"
    )
    return d


def class_cache():
    d = _canvas(
        "图 2-21  M10 缓存与并发控制核心类图",
        "以 PermissionCacheComponent 为中心；锁、幂等与防重放共用 Redis 访问边界。",
    )
    c = _box(d, "cache", 850, 620, 640, "PermissionCacheComponent",
             ["- redisTemplate: StringRedisTemplate",
              "- cacheTtl: long", "- cachePrefix: String",
              "- lockPrefix: String"],
             ["+ currentVersion(): long", "+ bumpVersion(): long",
              "+ getPermissionSnapshot(Long, String, long): String",
              "+ putPermissionSnapshot(Long, String, long, String): void",
              "+ tryLock(String, long): String",
              "+ unlock(String, String): boolean"],
             "«infrastructure component»", "infra")
    t1 = _box(d, "lock", 100, 110, 540, "BusinessLockExecutor",
              ["- permissionCache: PermissionCacheComponent",
               "- redisFailOpen: boolean"],
              ["+ execute(String, Supplier<T>): T"],
              "«component»", "infra")
    t2 = _box(d, "filter", 890, 110, 540, "IdempotencyFilter",
              ["- idempotencyStore: IdempotencyStore",
               "- objectMapper: ObjectMapper"],
              ["+ doFilterInternal(HttpServletRequest, HttpServletResponse, FilterChain): void"],
              "«servlet filter»", "caller")
    t3 = _box(d, "store", 1680, 110, 520, "IdempotencyStore",
              [], ["+ acquire(String, String, long): Status",
                   "+ complete(String, int, String, long): void", "+ release(String): void"],
              "«interface»", "interface")
    l = _box(d, "redisstore", 100, 640, 540, "RedisIdempotencyStore",
             ["- redisTemplate: StringRedisTemplate"],
             ["+ acquire(String, String, long): Status", "+ complete(String, int, String, long): void"],
             "«adapter»", "infra")
    r = _box(d, "replay", 1680, 640, 520, "ReplayGuard",
             [], ["+ check(String, String, long, long): void"],
             "«interface»", "interface")
    b1 = _box(d, "redisreplay", 890, 1210, 520, "RedisReplayGuard",
              ["- redisTemplate: StringRedisTemplate"],
              ["+ check(String, String, long, long): void"],
              "«adapter»", "infra")
    b2 = _box(d, "template", 100, 1210, 540, "StringRedisTemplate",
              [], ["+ opsForValue(): ValueOperations<String, String>",
                   "+ execute(RedisScript<T>, List<K>, Object...): T"],
              "«Spring Data Redis»", "infra")
    d.association([_anchor(t1, "bottom"), _anchor(c, "tl")], "permissionCache",
                  (690, 520), "lock", "cache")
    d.dependency([_anchor(t2, "bottom"), _anchor(c, "top")], "filter", "cache")
    d.edges.append({
        "points": [_anchor(t3, "bottom"), _anchor(c, "tr")],
        "kind": "implementation", "source": "store", "target": "cache",
    })
    _edge(d, c, l, "«uses»", "left", "right", "dependency")
    _edge(d, c, r, "«uses»", "right", "left", "dependency")
    _edge(d, c, b1, "«uses»", "bottom", "top", "dependency")
    _edge(d, c, b2, "redisTemplate", "bl", "tr")
    d.footer = (
        "本图仅展示核心类；LocalIdempotencyStore、LocalReplayGuard、OpenApiAuthInterceptor 为"
        "本地/开放接口适配实现，见类说明表。"
    )
    return d


def class_web():
    d = _canvas(
        "图 2-23  M11 接口适配与前端核心类图",
        "以 AuthInterceptor 为中心；过滤器、控制器、统一响应与异常处理构成请求管线。",
    )
    c = _box(d, "interceptor", 850, 620, 620, "AuthInterceptor",
             ["- authService: AuthUseCase", "- apiService: ApiUseCase",
              "- decisionService: DecisionUseCase", "- logService: LogUseCase"],
             ["+ preHandle(HttpServletRequest, HttpServletResponse, Object): boolean",
              "+ afterCompletion(HttpServletRequest, HttpServletResponse, Object, Exception): void",
              "+ bearerToken(String): String"],
             "«component»", "service")
    t1 = _box(d, "authctl", 100, 110, 520, "IdentityAuthController",
              ["- authService: AuthUseCase"],
              ["+ login(LoginRequest, HttpServletRequest): LoginResponse",
               "+ logout(String): void", "+ currentUser(Long, String): IdentityCurrentUserVO"],
              "«controller»", "caller")
    t2 = _box(d, "userctl", 890, 110, 520, "UserController",
              ["- accountService: AccountUseCase"],
              ["+ create(String, String, String, String, Long, String): Result<UserVO>",
               "+ page(int, int, Long, String): Result<PageResult<UserVO>>"],
              "«controller»", "caller")
    t3 = _box(d, "error", 1680, 110, 520, "GlobalExceptionHandler",
              [], ["+ handleBusiness(BusinessException): ResponseEntity<?>",
                   "+ handleValidation(Exception, HttpServletRequest): ResponseEntity<?>",
                   "+ handleInternal(Exception): ResponseEntity<?>"],
              "«controller advice»", "infra")
    l = _box(d, "idem", 100, 640, 520, "IdempotencyFilter",
             ["- idempotencyStore: IdempotencyStore"],
             ["+ doFilterInternal(HttpServletRequest, HttpServletResponse, FilterChain): void"],
             "«servlet filter»", "infra")
    r = _box(d, "webcfg", 1680, 640, 520, "WebConfig",
             ["- authInterceptor: AuthInterceptor",
              "- openApiAuthInterceptor: OpenApiAuthInterceptor"],
             ["+ addInterceptors(InterceptorRegistry): void",
              "+ addCorsMappings(CorsRegistry): void"],
             "«configuration»", "infra")
    b1 = _box(d, "result", 100, 1210, 520, "Result<T>",
              ["- code: int", "- message: String", "- data: T",
               "- requestId: String", "- timestamp: LocalDateTime"],
              ["+ success(T): Result<T>", "+ fail(ErrorCode, String): Result<T>"],
              "«response envelope»", "domain")
    b2 = _box(d, "page", 890, 1210, 520, "PageResult<T>",
              ["- total: long", "- page: int", "- pageSize: int",
               "- list: List<T>"],
              ["+ of(Page<T>): PageResult<T>"],
              "«response envelope»", "domain")
    d.dependency([_anchor(t1, "bottom"), _anchor(c, "tl")], "authctl", "interceptor")
    d.dependency([_anchor(t2, "bottom"), _anchor(c, "top")], "userctl", "interceptor")
    d.dependency([_anchor(t3, "bottom"), _anchor(c, "tr")], "error", "interceptor")
    _edge(d, c, l, "«precedes»", "left", "right", "dependency")
    _edge(d, c, r, "«registers»", "right", "left", "dependency")
    _edge(d, c, b1, "«returns»", "bl", "tr", "dependency")
    _edge(d, c, b2, "«returns»", "bottom", "top", "dependency")
    d.footer = (
        "本图仅展示核心类；RequestIdFilter、其余管理端 Controller、OpenApiAuthInterceptor、"
        "CachedBodyHttpServletRequest 见类说明表。"
    )
    return d


# ---------------------------------------------------------------------------
# sequence diagram helpers
# ---------------------------------------------------------------------------

def _seq(title, subtitle, footer, width, height, lifelines):
    s = DrawioSequence(width, height, title, subtitle, footer)
    for key, obj, cls, x, meta in lifelines:
        s.lifeline(key, obj, cls, x, meta=meta, max_width=400)
    return s


def _call(s, src, tgt, y, label, src_act, tgt_act, reply=None, reply_y=None,
          exception=False):
    s.sync(src, tgt, y, label, src_act, tgt_act)
    if reply is not None:
        s.reply(tgt, src, reply_y or y + 60, reply, tgt_act, src_act,
                exception=exception)


# ---------------------------------------------------------------------------
# M01 sequences
# ---------------------------------------------------------------------------

def seq_auth_normal():
    ll = [
        ("ui", "loginPage", "LoginPage", 180, False),
        ("ctl", "authController", "IdentityAuthController", 640, False),
        ("adapter", "authService", "DddAuthService", 1100, False),
        ("uc", "authentication", "AuthenticationUseCase", 1560, False),
        ("urepo", "userRepository", "UserAccountRepository", 2040, False),
        ("pwd", "passwordVerifier", "PasswordVerifier", 2500, False),
        ("issuer", "tokenIssuer", "AccessTokenIssuer", 2940, False),
        ("trepo", "tokenRepository", "TokenSessionRepository", 3400, False),
        ("audit", "auditTrail", "AuditTrail", 3840, False),
    ]
    s = _seq(
        "图 2-2  M01 登录认证正常流（方法级）",
        "前置条件：账号存在、未删除、密码正确且状态为 NORMAL；对应概要设计图 4-5（登录与令牌签发）。",
        "同步调用编号；回复与异常不编号。对应需求 FR-31、FR-32、FR-34；类方法见 2.1.2。",
        4260, 1780, ll,
    )
    ui = s.activation("ui", 170, 1660, name="a-ui")
    ctl = s.activation("ctl", 170, 1660, name="a-ctl")
    ad = s.activation("adapter", 240, 1600, name="a-adapter")
    uc = s.activation("uc", 310, 1540, name="a-uc")
    _call(s, "ui", "ctl", 170, "login(username, password, systems)", ui, ctl)
    _call(s, "ctl", "adapter", 240, "authService.login(request)", ctl, ad)
    _call(s, "adapter", "uc", 310, "login(LoginCommand)", ad, uc)
    a1 = s.activation("urepo", 390, 470, name="a-find")
    _call(s, "uc", "urepo", 390, "findByUserNo(username)", uc, a1,
          "Optional<UserAccount>", 470)
    a2 = s.activation("pwd", 540, 620, name="a-verify")
    _call(s, "uc", "pwd", 540, "verify(password, passwordHash)", uc, a2,
          "true", 620)
    a3 = s.activation("issuer", 690, 780, name="a-issue")
    _call(s, "uc", "issuer", 690, "issue(userNo, systems)", uc, a3,
          "IssuedToken(value, expiresIn)", 780)
    a4 = s.activation("trepo", 850, 950, name="a-save-token")
    _call(s, "uc", "trepo", 850, "save(session)", uc, a4,
          "TokenSession", 950)
    a5 = s.activation("urepo", 1010, 1100, name="a-record-login")
    _call(s, "uc", "urepo", 1010, "save(user.recordLogin(now))", uc, a5,
          "UserAccount", 1100)
    a6 = s.activation("audit", 1170, 1270, name="a-audit-ok")
    _call(s, "uc", "audit", 1170, "recordLogin(userId, userNo, systemCode, true, requestId)",
          uc, a6, "void", 1270)
    s.reply("uc", "adapter", 1340, "LoginResult(accessToken, ...)", uc, ad)
    s.reply("adapter", "ctl", 1420, "LoginResponse", ad, ctl)
    s.reply("ctl", "ui", 1500, "200 LoginResponse", ctl, ui)
    return s


def seq_auth_exception():
    ll = [
        ("ui", "loginPage", "LoginPage", 180, False),
        ("ctl", "authController", "IdentityAuthController", 700, False),
        ("adapter", "authService", "DddAuthService", 1220, False),
        ("uc", "authentication", "AuthenticationUseCase", 1740, False),
        ("urepo", "userRepository", "UserAccountRepository", 2260, False),
        ("pwd", "passwordVerifier", "PasswordVerifier", 2740, False),
        ("audit", "auditTrail", "AuditTrail", 3220, False),
    ]
    s = _seq(
        "图 2-3  M01 登录认证异常流（方法级）",
        "异常场景：账号不存在或密码错误。账号不存在与密码错误返回同一错误，避免账号枚举。",
        "对应需求 FR-31、FR-32、NFR-03；异常码 2001 UNAUTHENTICATED，HTTP 401。",
        3640, 1520, ll,
    )
    ui = s.activation("ui", 170, 1400, name="a-ui")
    ctl = s.activation("ctl", 170, 1400, name="a-ctl")
    ad = s.activation("adapter", 240, 1340, name="a-adapter")
    uc = s.activation("uc", 310, 1280, name="a-uc")
    _call(s, "ui", "ctl", 170, "login(username, password, systems)", ui, ctl)
    _call(s, "ctl", "adapter", 240, "authService.login(request)", ctl, ad)
    _call(s, "adapter", "uc", 310, "login(LoginCommand)", ad, uc)
    a1 = s.activation("urepo", 390, 500, name="a-find-fail")
    _call(s, "uc", "urepo", 390, "findByUserNo(username)", uc, a1,
          "Optional.empty()", 500)
    a2 = s.activation("pwd", 570, 660, name="a-verify-fail")
    _call(s, "uc", "pwd", 570, "verify(password, passwordHash)", uc, a2,
          "false（用户存在时）", 660)
    a3 = s.activation("audit", 730, 840, name="a-audit-fail")
    _call(s, "uc", "audit", 730,
          "recordLogin(username, systemCode, false, requestId)",
          uc, a3, "void", 840)
    s.reply("uc", "adapter", 940,
            "throw UseCaseException(UNAUTHENTICATED)", uc, ad, exception=True)
    s.reply("adapter", "ctl", 1030,
            "UseCaseException(UNAUTHENTICATED, 2001)", ad, ctl, exception=True)
    s.reply("ctl", "ui", 1130, "401 {code:2001, message:账号或密码错误}",
            ctl, ui, exception=True)
    return s


# ---------------------------------------------------------------------------
# M02 sequences
# ---------------------------------------------------------------------------

def seq_account_normal():
    ll = [
        ("ui", "userPage", "UserPage", 180, False),
        ("ctl", "userController", "UserController", 680, False),
        ("adapter", "accountService", "DddAccountService", 1180, False),
        ("uc", "accountUseCase", "AccountManagementUseCase", 1680, False),
        ("urepo", "userRepository", "UserAccountRepository", 2180, False),
        ("user", "user", "UserAccount", 2600, False),
        ("trepo", "tokenRepository", "TokenSessionRepository", 3060, False),
        ("audit", "auditTrail", "AuditTrail", 3500, False),
    ]
    s = _seq(
        "图 2-5  M02 账号状态变更正常流（方法级）",
        "前置条件：目标账号存在且未封存；本图场景为 NORMAL → DISABLED，非正常状态触发令牌吊销。",
        "对应需求 FR-02、FR-05、FR-34；账号状态迁移见概要设计图 4-2，概设无对应系统级时序图。",
        3920, 1700, ll,
    )
    ui = s.activation("ui", 170, 1580, name="a-ui")
    ctl = s.activation("ctl", 170, 1580, name="a-ctl")
    ad = s.activation("adapter", 240, 1520, name="a-adapter")
    uc = s.activation("uc", 310, 1460, name="a-uc")
    _call(s, "ui", "ctl", 170, "changeStatus(userId, 'DISABLED', reason)", ui, ctl)
    _call(s, "ctl", "ad", 240, "changeStatus(userId, targetStatus, reason, operatorId)", ctl, ad)
    _call(s, "ad", "uc", 310, "changeStatus(userId, targetStatus, reason, operatorId)", ad, uc)
    a1 = s.activation("urepo", 390, 480, name="a-require")
    _call(s, "uc", "urepo", 390, "findById(userId)", uc, a1,
          "Optional<UserAccount>", 480)
    a2 = s.activation("user", 550, 640, name="a-change")
    _call(s, "uc", "user", 550, "changeStatus(DISABLED, operatorId, now)", uc, a2,
          "UserAccount(changed)", 640)
    a3 = s.activation("urepo", 710, 800, name="a-save")
    _call(s, "uc", "urepo", 710, "save(changed)", uc, a3, "UserAccount(saved)", 800)
    a4 = s.activation("trepo", 870, 970, name="a-revoke")
    _call(s, "uc", "trepo", 870, "revokeAllForUser(userId, now)", uc, a4,
          "void", 970)
    a5 = s.activation("audit", 1040, 1140, name="a-audit")
    _call(s, "uc", "audit", 1040,
          "recordPermissionChange(operatorId, 'CHANGE_USER_STATUS', target, before, after)",
          uc, a5, "void", 1140)
    s.reply("uc", "ad", 1220, "UserAccount(saved)", uc, ad)
    s.reply("ad", "ctl", 1300, "UserVO（脱敏）", ad, ctl)
    s.reply("ctl", "ui", 1380, "200 UserVO", ctl, ui)
    return s


def seq_account_exception():
    ll = [
        ("ui", "userPage", "UserPage", 180, False),
        ("ctl", "userController", "UserController", 700, False),
        ("adapter", "accountService", "DddAccountService", 1220, False),
        ("uc", "accountUseCase", "AccountManagementUseCase", 1740, False),
        ("urepo", "userRepository", "UserAccountRepository", 2260, False),
        ("user", "user", "UserAccount", 2680, False),
        ("audit", "auditTrail", "AuditTrail", 3120, False),
    ]
    s = _seq(
        "图 2-6  M02 封存异常流（方法级）",
        "异常场景：账号已封存后再次提交封存。封存不可逆，系统拒绝并保留原状态与审计。",
        "对应需求 FR-05、FR-42；异常码 3004 USER_ALREADY_SEALED，HTTP 409。",
        3540, 1460, ll,
    )
    ui = s.activation("ui", 170, 1340, name="a-ui")
    ctl = s.activation("ctl", 170, 1340, name="a-ctl")
    ad = s.activation("adapter", 240, 1280, name="a-adapter")
    uc = s.activation("uc", 310, 1220, name="a-uc")
    _call(s, "ui", "ctl", 170, "changeStatus(userId, 'SEALED', reason)", ui, ctl)
    _call(s, "ctl", "ad", 240, "changeStatus(userId, targetStatus, reason, operatorId)", ctl, ad)
    _call(s, "ad", "uc", 310, "changeStatus(userId, targetStatus, reason, operatorId)", ad, uc)
    a1 = s.activation("urepo", 390, 480, name="a-require")
    _call(s, "uc", "urepo", 390, "findById(userId)", uc, a1,
          "Optional<UserAccount>", 480)
    a2 = s.activation("user", 550, 660, name="a-sealed")
    _call(s, "uc", "user", 550, "changeStatus(SEALED, operatorId, now)", uc, a2,
          "throw DomainRuleException(USER_ALREADY_SEALED)", 660, exception=True)
    s.reply("uc", "ad", 760,
            "UseCaseException(USER_ALREADY_SEALED, 3004)", uc, ad, exception=True)
    s.reply("ad", "ctl", 850,
            "UseCaseException(USER_ALREADY_SEALED, 3004)", ad, ctl, exception=True)
    s.reply("ctl", "ui", 950, "409 {code:3004, message:用户已封存}",
            ctl, ui, exception=True)
    return s


# ---------------------------------------------------------------------------
# M04 sequences
# ---------------------------------------------------------------------------

def seq_role_normal():
    ll = [
        ("ui", "rolePage", "RolePage", 180, False),
        ("ctl", "roleController", "RoleController", 680, False),
        ("adapter", "roleService", "DddRoleService", 1180, False),
        ("uc", "roleUseCase", "RoleManagementUseCase", 1680, False),
        ("urepo", "userRepository", "UserAccountRepository", 2180, False),
        ("rrepo", "roleRepository", "RoleRepository", 2620, False),
        ("grepo", "grantRepository", "RoleGrantRepository", 3060, False),
        ("audit", "auditTrail", "AuditTrail", 3500, False),
    ]
    s = _seq(
        "图 2-8  M04 用户角色授予正常流（方法级）",
        "前置条件：目标用户可认证、角色启用、无互斥冲突、操作人权限覆盖角色权限、失效时间合法。",
        "对应需求 FR-14、FR-27、FR-42；对应概要设计图 4-7（角色权限变更，用户角色授予为同构流程）。",
        3920, 1780, ll,
    )
    ui = s.activation("ui", 170, 1660, name="a-ui")
    ctl = s.activation("ctl", 170, 1660, name="a-ctl")
    ad = s.activation("adapter", 240, 1600, name="a-adapter")
    uc = s.activation("uc", 310, 1540, name="a-uc")
    _call(s, "ui", "ctl", 170, "grantRole(userId, roleId, expireTime)", ui, ctl)
    _call(s, "ctl", "ad", 240, "grantRole(userId, roleId, expireTime, grantBy, reason)", ctl, ad)
    _call(s, "ad", "uc", 310, "grantRole(GrantRoleCommand)", ad, uc)
    a1 = s.activation("urepo", 390, 480, name="a-user")
    _call(s, "uc", "urepo", 390, "findById(userId)", uc, a1,
          "Optional<UserAccount>", 480)
    a2 = s.activation("rrepo", 550, 650, name="a-role")
    _call(s, "uc", "rrepo", 550, "findById(roleId)", uc, a2,
          "Optional<Role>", 650)
    a3 = s.activation("grepo", 720, 820, name="a-existing")
    _call(s, "uc", "grepo", 720, "findByUserIdAndRoleId(userId, roleId)", uc, a3,
          "Optional.empty()", 820)
    s.note(1690, 870, 300,
           ["RoleGrant.grant(userId, roleId, now, ...)", "静态工厂：创建待保存实体"])
    a5 = s.activation("grepo", 1060, 1160, name="a-save")
    _call(s, "uc", "grepo", 1060, "save(grant)", uc, a5, "RoleGrant(saved)", 1160)
    a6 = s.activation("audit", 1230, 1340, name="a-audit")
    _call(s, "uc", "audit", 1230,
          "recordPermissionChange(grantBy, 'GRANT_ROLE', target, before, after)",
          uc, a6, "void", 1340)
    s.reply("uc", "ad", 1420, "RoleGrant(saved)", uc, ad)
    s.reply("ad", "ctl", 1500, "RoleGrantVO", ad, ctl)
    s.reply("ctl", "ui", 1580, "200 Result", ctl, ui)
    return s


def seq_role_exception():
    ll = [
        ("ui", "rolePage", "RolePage", 180, False),
        ("ctl", "roleController", "RoleController", 700, False),
        ("adapter", "roleService", "DddRoleService", 1220, False),
        ("uc", "roleUseCase", "RoleManagementUseCase", 1740, False),
        ("urepo", "userRepository", "UserAccountRepository", 2240, False),
        ("rrepo", "roleRepository", "RoleRepository", 2680, False),
        ("grepo", "grantRepository", "RoleGrantRepository", 3120, False),
        ("xrepo", "roleExclusionRepository", "RoleExclusionRepository", 3560, False),
    ]
    s = _seq(
        "图 2-9  M04 角色授予异常流：互斥冲突（方法级）",
        "异常场景：用户已持有与目标角色互斥的有效角色。系统拒绝授予且不写入授权记录。",
        "对应需求 FR-14、NFR-02；异常码 3011 ROLE_EXCLUSION_CONFLICT，HTTP 409。",
        3980, 1560, ll,
    )
    ui = s.activation("ui", 170, 1440, name="a-ui")
    ctl = s.activation("ctl", 170, 1440, name="a-ctl")
    ad = s.activation("adapter", 240, 1380, name="a-adapter")
    uc = s.activation("uc", 310, 1320, name="a-uc")
    _call(s, "ui", "ctl", 170, "grantRole(userId, roleId, expireTime)", ui, ctl)
    _call(s, "ctl", "ad", 240, "grantRole(userId, roleId, expireTime, grantBy, reason)", ctl, ad)
    _call(s, "ad", "uc", 310, "grantRole(GrantRoleCommand)", ad, uc)
    a1 = s.activation("urepo", 390, 480, name="a-user")
    _call(s, "uc", "urepo", 390, "findById(userId)", uc, a1,
          "Optional<UserAccount>", 480)
    a2 = s.activation("rrepo", 550, 650, name="a-role")
    _call(s, "uc", "rrepo", 550, "findById(roleId)", uc, a2,
          "Optional<Role>", 650)
    a3 = s.activation("grepo", 720, 820, name="a-grants")
    _call(s, "uc", "grepo", 720, "findByUserId(userId)", uc, a3,
          "List<RoleGrant>（含互斥角色）", 820)
    a4 = s.activation("xrepo", 890, 990, name="a-exclusions")
    _call(s, "uc", "xrepo", 890, "findByRole(roleId)", uc, a4,
          "List<RoleExclusion>（命中冲突）", 990)
    s.reply("uc", "ad", 1090,
            "UseCaseException(ROLE_EXCLUSION_CONFLICT, 3011)",
            uc, ad, exception=True)
    s.reply("ad", "ctl", 1180,
            "UseCaseException(ROLE_EXCLUSION_CONFLICT, 3011)",
            ad, ctl, exception=True)
    s.reply("ctl", "ui", 1270, "409 {code:3011, message:角色与已授予角色互斥}",
            ctl, ui, exception=True)
    return s


# ---------------------------------------------------------------------------
# M07 sequences
# ---------------------------------------------------------------------------

def seq_decision_normal():
    ll = [
        ("browser", "browser", "管理端页面", 180, False),
        ("interceptor", "authInterceptor", "AuthInterceptor", 720, False),
        ("auth", "authService", "DddAuthService", 1240, False),
        ("authuc", "authentication", "AuthenticationUseCase", 1740, False),
        ("decision", "decisionService", "DddDecisionService", 2240, False),
        ("permuc", "permissionAccess", "PermissionAccessUseCase", 2740, False),
        ("urepo", "userRepository", "UserAccountRepository", 3240, False),
        ("grepo", "grantRepository", "RoleGrantRepository", 3680, False),
        ("rrepo", "roleRepository", "RoleRepository", 4120, False),
        ("pcatrepo", "permissionCatalog", "PermissionCatalogRepository", 4560, False),
    ]
    s = _seq(
        "图 2-11  M07 管理端鉴权正常流（方法级）",
        "前置条件：请求携带有效 Bearer 令牌，API 已登记并映射前端权限，用户拥有该权限；请求示例 GET /api/v1/users。",
        "对应需求 FR-33、FR-37、FR-38、FR-39；对应概要设计图 4-6（服务端 API 鉴权决策）。",
        5000, 2100, ll,
    )
    b = s.activation("browser", 170, 1980, name="a-browser")
    i = s.activation("interceptor", 170, 1980, name="a-interceptor")
    au = s.activation("auth", 250, 640, name="a-auth")
    auc = s.activation("authuc", 320, 620, name="a-authuc")
    de = s.activation("decision", 700, 1700, name="a-decision")
    pu = s.activation("permuc", 780, 1620, name="a-permuc")
    _call(s, "browser", "interceptor", 170, "preHandle(request, response, handler)", b, i)
    _call(s, "interceptor", "auth", 250, "authenticateSession(token)", i, au)
    _call(s, "auth", "authuc", 320, "authenticate(token)", au, auc)
    s.note(1720, 380, 470,
           ["TokenSessionRepository.findByTokenHash(hash(token))",
            "→ TokenSession(active, not expired)"])
    s.reply("authuc", "auth", 580, "AuthenticatedPrincipal(userId, systemCode)",
            auc, au)
    s.reply("auth", "interceptor", 620, "AuthenticatedSession", au, i)
    _call(s, "interceptor", "decision", 700, "hasPermission(userId, 'ADMIN', permissionId)",
          i, de)
    _call(s, "decision", "permuc", 780, "hasPermission(userId, 'ADMIN', permissionId)",
          de, pu)
    a2 = s.activation("urepo", 860, 960, name="a-user")
    _call(s, "permuc", "urepo", 860, "findById(userId)", pu, a2,
          "Optional<UserAccount>", 960)
    a3 = s.activation("grepo", 1030, 1130, name="a-grants")
    _call(s, "permuc", "grepo", 1030, "findByUserId(userId)", pu, a3,
          "List<RoleGrant>", 1130)
    a4 = s.activation("rrepo", 1200, 1300, name="a-roles")
    _call(s, "permuc", "rrepo", 1200, "findAll()", pu, a4, "List<Role>", 1300)
    a5 = s.activation("pcatrepo", 1370, 1480, name="a-facts")
    _call(s, "permuc", "pcatrepo", 1370, "findFacts(permissionIds)", pu, a5,
          "List<PermissionFact>", 1480)
    s.note(2720, 1500, 320, ["PermissionResolver.resolve(...)", "→ Set<Long> 权限集合"])
    s.reply("permuc", "decision", 1600, "Set<Long>（包含 permissionId）", pu, de)
    s.reply("decision", "interceptor", 1680, "true", de, i)
    s.reply("interceptor", "browser", 1760, "放行 → Controller → 200", i, b)
    return s


def seq_decision_exception():
    ll = [
        ("browser", "browser", "管理端页面", 180, False),
        ("interceptor", "authInterceptor", "AuthInterceptor", 760, False),
        ("auth", "authService", "DddAuthService", 1300, False),
        ("authuc", "authentication", "AuthenticationUseCase", 1820, False),
        ("decision", "decisionService", "DddDecisionService", 2340, False),
        ("permuc", "permissionAccess", "PermissionAccessUseCase", 2860, False),
        ("urepo", "userRepository", "UserAccountRepository", 3380, False),
        ("grepo", "grantRepository", "RoleGrantRepository", 3820, False),
    ]
    s = _seq(
        "图 2-12  M07 鉴权异常流：无功能权限（方法级）",
        "异常场景：令牌有效，但用户在 ADMIN 系统未获得该 API 映射的前端权限（含未登记/未映射）；请求示例 PUT /api/v1/users/{id}/status。",
        "对应需求 FR-37、NFR-03；异常码 2007 NO_FUNCTION_PERM，HTTP 403。",
        4240, 1740, ll,
    )
    b = s.activation("browser", 170, 1620, name="a-browser")
    i = s.activation("interceptor", 170, 1620, name="a-interceptor")
    au = s.activation("auth", 250, 600, name="a-auth")
    auc = s.activation("authuc", 320, 580, name="a-authuc")
    de = s.activation("decision", 660, 1320, name="a-decision")
    pu = s.activation("permuc", 740, 1240, name="a-permuc")
    _call(s, "browser", "interceptor", 170, "preHandle(request, response, handler)", b, i)
    _call(s, "interceptor", "auth", 250, "authenticateSession(token)", i, au)
    _call(s, "auth", "authuc", 320, "authenticate(token)", au, auc)
    s.note(1800, 380, 470,
           ["TokenSessionRepository.findByTokenHash(hash(token))",
            "→ TokenSession(active, not expired)"])
    s.reply("authuc", "auth", 550, "AuthenticatedPrincipal", auc, au)
    s.reply("auth", "interceptor", 600, "AuthenticatedSession", au, i)
    _call(s, "interceptor", "decision", 660,
          "hasPermission(userId, 'ADMIN', permissionId)", i, de)
    _call(s, "decision", "permuc", 740, "hasPermission(userId, 'ADMIN', permissionId)",
          de, pu)
    a2 = s.activation("urepo", 820, 910, name="a-user")
    _call(s, "permuc", "urepo", 820, "findById(userId)", pu, a2,
          "Optional<UserAccount>", 910)
    a3 = s.activation("grepo", 980, 1080, name="a-grants")
    _call(s, "permuc", "grepo", 980, "findByUserId(userId)", pu, a3,
          "List<RoleGrant>（无目标权限）", 1080)
    s.reply("permuc", "decision", 1160, "Set<Long>（不含 permissionId）", pu, de)
    s.reply("decision", "interceptor", 1240, "false", de, i)
    s.reply("interceptor", "browser", 1340,
            "403 {code:2007, message:无功能权限}", i, b, exception=True)
    return s


# ---------------------------------------------------------------------------
# non-core sequences
# ---------------------------------------------------------------------------

def seq_org_normal():
    ll = [
        ("ui", "orgPage", "OrganizationPage", 180, False),
        ("ctl", "orgController", "OrganizationController", 720, False),
        ("adapter", "organizationService", "DddOrganizationService", 1260, False),
        ("uc", "organizationUseCase", "OrganizationUseCase", 1780, False),
        ("repo", "organizationRepository", "OrganizationRepository", 2280, False),
        ("org", "node", "Organization", 2700, False),
        ("audit", "auditTrail", "AuditTrail", 3160, False),
    ]
    s = _seq(
        "图 2-14  M03 组织节点移动正常流（方法级）",
        "前置条件：节点与新上级均存在；新上级不是自身或后代；新上级层级高于本节点。",
        "对应需求 FR-09；概设无对应系统级时序图，组织移动规则见本文 2.5.4。",
        3580, 1840, ll,
    )
    ui = s.activation("ui", 170, 1760, name="a-ui")
    ctl = s.activation("ctl", 170, 1720, name="a-ctl")
    ad = s.activation("adapter", 240, 1660, name="a-adapter")
    uc = s.activation("uc", 310, 1600, name="a-uc")
    _call(s, "ui", "ctl", 170, "move(orgId, newParentId)", ui, ctl)
    _call(s, "ctl", "ad", 240, "move(orgId, newParentId, operatorId)", ctl, ad)
    _call(s, "ad", "uc", 310, "move(orgId, newParentId, operatorId)", ad, uc)
    a1 = s.activation("repo", 390, 480, name="a-node")
    _call(s, "uc", "repo", 390, "findById(orgId)", uc, a1,
          "Optional<Organization>", 480)
    a2 = s.activation("repo", 550, 640, name="a-parent")
    _call(s, "uc", "repo", 550, "findById(newParentId)", uc, a2,
          "Optional<Organization>", 640)
    a3 = s.activation("org", 710, 810, name="a-check")
    _call(s, "uc", "org", 710, "parent.contains(orgId)", uc, a3,
          "false（无环）", 810)
    a4 = s.activation("repo", 880, 980, name="a-descendants")
    _call(s, "uc", "repo", 880, "findByAncestorsPrefix(node.selfPath())", uc, a4,
          "List<Organization>", 980)
    a5 = s.activation("org", 1050, 1170, name="a-reparent")
    _call(s, "uc", "org", 1050, "node.reparent(parent, operatorId, now)", uc, a5,
          "Organization(moved)", 1170)
    a6 = s.activation("repo", 1240, 1330, name="a-save")
    _call(s, "uc", "repo", 1240, "saveAll(refreshedDescendants)", uc, a6,
          "List<Organization>", 1330)
    a7 = s.activation("audit", 1400, 1500, name="a-audit")
    _call(s, "uc", "audit", 1400, "recordPermissionChange(operatorId, 'MOVE_ORGANIZATION', target, before, after)",
          uc, a7, "void", 1500)
    s.reply("uc", "ad", 1570, "Organization", uc, ad)
    s.reply("ad", "ctl", 1620, "OrganizationVO", ad, ctl)
    s.reply("ctl", "ui", 1670, "200 Result", ctl, ui)
    return s


def seq_permission_normal():
    ll = [
        ("ui", "permissionPage", "PermissionPage", 180, False),
        ("ctl", "permissionController", "PermissionController", 700, False),
        ("adapter", "permissionService", "DddPermissionService", 1220, False),
        ("uc", "catalogUseCase", "PermissionCatalogUseCase", 1740, False),
        ("srepo", "systemRepository", "SystemRepository", 2240, False),
        ("prepo", "permissionRepository", "PermissionAdministrationRepository", 2700, False),
        ("node", "permissionNode", "PermissionNode", 3180, False),
    ]
    s = _seq(
        "图 2-16  M05 前端权限登记正常流（方法级）",
        "前置条件：系统存在且未删除；父权限（如有）属于同一系统；权限编码在系统内唯一。",
        "对应需求 FR-17、FR-18、NFR-13；异常路径见 2.6.5 文字说明。",
        3600, 1580, ll,
    )
    ui = s.activation("ui", 170, 1460, name="a-ui")
    ctl = s.activation("ctl", 170, 1460, name="a-ctl")
    ad = s.activation("adapter", 240, 1400, name="a-adapter")
    uc = s.activation("uc", 310, 1340, name="a-uc")
    _call(s, "ui", "ctl", 170, "create(systemId, parentId, code, name, type, action)", ui, ctl)
    _call(s, "ctl", "ad", 240, "create(systemId, parentId, code, action)", ctl, ad)
    _call(s, "ad", "uc", 310, "create(systemId, parentId, code, action)", ad, uc)
    a1 = s.activation("srepo", 390, 480, name="a-system")
    _call(s, "uc", "srepo", 390, "findById(systemId)", uc, a1,
          "Optional<BusinessSystem>", 480)
    a2 = s.activation("prepo", 550, 650, name="a-parent")
    _call(s, "uc", "prepo", 550, "findById(parentId)", uc, a2,
          "Optional<PermissionNode>", 650)
    a3 = s.activation("prepo", 720, 820, name="a-code")
    _call(s, "uc", "prepo", 720, "findBySystemAndCode(systemId, code)", uc, a3,
          "Optional.empty()", 820)
    a4 = s.activation("node", 890, 1000, name="a-create")
    _call(s, "uc", "node", 890, "PermissionNode.create(systemId, parentId, code, action, now)", uc, a4,
          "PermissionNode", 1000)
    a5 = s.activation("prepo", 1070, 1170, name="a-save")
    _call(s, "uc", "prepo", 1070, "save(node)", uc, a5, "PermissionNode(saved)", 1170)
    s.reply("uc", "ad", 1240, "PermissionNode", uc, ad)
    s.reply("ad", "ctl", 1310, "PermissionVO", ad, ctl)
    s.reply("ctl", "ui", 1380, "200 Result", ctl, ui)
    return s


def seq_audit_normal():
    ll = [
        ("ui", "auditPage", "AuditPage", 180, False),
        ("ctl", "logController", "LogController", 700, False),
        ("uc", "auditUseCase", "AuditQueryUseCase", 1220, False),
        ("repo", "auditRepository", "AuditQueryRepository", 1740, False),
        ("entry", "entry", "AuditEntry", 2180, False),
    ]
    s = _seq(
        "图 2-18  M08 审计日志查询与导出正常流（方法级）",
        "前置条件：查询条件合法（logType ∈ {ACTION, PERMISSION_CHANGE}，success ∈ {0,1}，时间范围有效）。",
        "对应需求 FR-44～FR-47、NFR-09；异常路径见 2.7.5 文字说明。",
        2600, 1440, ll,
    )
    ui = s.activation("ui", 170, 1320, name="a-ui")
    ctl1 = s.activation("ctl", 170, 560, name="a-ctl-page")
    uc1 = s.activation("uc", 240, 540, name="a-uc-page")
    ctl2 = s.activation("ctl", 610, 1350, name="a-ctl-export")
    uc2 = s.activation("uc", 680, 1300, name="a-uc-export")
    _call(s, "ui", "ctl", 170, "page(query, page=1, size=20)", ui, ctl1)
    _call(s, "ctl", "uc", 240, "page(AuditQuery, 1, 20)", ctl1, uc1)
    a1 = s.activation("repo", 330, 450, name="a-page")
    _call(s, "uc", "repo", 330, "findPage(normalized, page, pageSize)", uc1, a1,
          "DomainPage<AuditEntry>", 450)
    s.reply("uc", "ctl", 530, "DomainPage<AuditEntry>", uc1, ctl1)
    _call(s, "ui", "ctl", 610, "export(query)", ui, ctl2)
    _call(s, "ctl", "uc", 680, "export(AuditQuery)", ctl2, uc2)
    a2 = s.activation("repo", 760, 900, name="a-export")
    _call(s, "uc", "repo", 760, "findForExport(normalized, 100000)", uc2, a2,
          "List<AuditEntry>", 900)
    s.note(1240, 950, 320, ["AuditQueryUseCase.csv(entries)", "→ 防公式注入转义"])
    s.reply("uc", "ctl", 1120, "String csv", uc2, ctl2)
    s.reply("ctl", "ui", 1200, "200 text/csv（Content-Disposition）", ctl2, ui)
    return s


def seq_crypto_normal():
    ll = [
        ("ui", "userPage", "UserPage", 180, False),
        ("ctl", "userController", "UserController", 680, False),
        ("uc", "accountUseCase", "AccountManagementUseCase", 1200, False),
        ("port", "crypto", "AccountCrypto", 1720, False),
        ("aes", "aesNameCipher", "AesNameCipher", 2220, False),
        ("comp", "cryptoComponent", "CryptoComponent", 2720, False),
        ("repo", "userRepository", "UserAccountRepository", 3220, False),
    ]
    s = _seq(
        "图 2-20  M09 敏感字段加密正常流（方法级）",
        "前置条件：姓名非空；AES 密钥与 HMAC 检索密钥已由环境变量注入。",
        "GCM 参数为 AES/GCM/NoPadding、12 字节随机 IV；对应需求 FR-48、FR-49、NFR-01；异常路径见 2.8.5 文字说明。",
        3640, 1480, ll,
    )
    ui = s.activation("ui", 170, 1360, name="a-ui")
    ctl = s.activation("ctl", 170, 1360, name="a-ctl")
    uc = s.activation("uc", 240, 1300, name="a-uc")
    _call(s, "ui", "ctl", 170, "create(userNo, password, realName, phone, orgId)", ui, ctl)
    _call(s, "ctl", "uc", 240, "create(userNo, password, realName, phone, orgId)", ctl, uc)
    a1 = s.activation("port", 330, 430, name="a-encrypt")
    _call(s, "uc", "port", 330, "encrypt(realName)", uc, a1,
          "v1:Base64(IV‖密文‖Tag)", 430)
    a2 = s.activation("aes", 500, 610, name="a-aes")
    _call(s, "uc", "aes", 500, "encrypt(realName)", uc, a2, "ciphertext", 610)
    a3 = s.activation("comp", 680, 800, name="a-gcm")
    _call(s, "uc", "comp", 680, "encrypt(realName)", uc, a3,
          "ciphertext", 800)
    a4 = s.activation("port", 870, 960, name="a-hash")
    _call(s, "uc", "port", 870, "hash(realName)", uc, a4, "HMAC-SHA256", 960)
    a5 = s.activation("repo", 1030, 1140, name="a-save")
    _call(s, "uc", "repo", 1030, "save(user)", uc, a5, "UserAccount(saved)", 1140)
    s.reply("uc", "ctl", 1220, "UserAccount", uc, ctl)
    s.reply("ctl", "ui", 1300, "200 UserVO（脱敏）", ctl, ui)
    return s


def seq_cache_normal():
    ll = [
        ("browser", "browser", "管理端页面", 180, False),
        ("filter", "idempotencyFilter", "IdempotencyFilter", 760, False),
        ("store", "idempotencyStore", "IdempotencyStore", 1300, False),
        ("redisstore", "redisStore", "RedisIdempotencyStore", 1840, False),
        ("redis", "redisTemplate", "StringRedisTemplate", 2360, False),
        ("controller", "controller", "UserController", 2860, False),
    ]
    s = _seq(
        "图 2-22  M10 写请求幂等与锁控制正常流（方法级）",
        "前置条件：POST/PUT/DELETE/PATCH 请求携带合法 Idempotency-Key；Redis 可用；请求示例 PUT /users/{id}/status。",
        "Redis 侧以 SETNX + EX 实现；对应需求 FR-41、NFR-08；异常路径（key 冲突、Redis 不可用）见 2.9.5 文字说明。",
        3280, 1540, ll,
    )
    b = s.activation("browser", 170, 1420, name="a-browser")
    f = s.activation("filter", 170, 1420, name="a-filter")
    st = s.activation("store", 240, 1080, name="a-store")
    rs = s.activation("redisstore", 310, 1000, name="a-redisstore")
    rt = s.activation("redis", 380, 600, name="a-acquire")
    c = s.activation("controller", 800, 1030, name="a-controller")
    a = s.activation("store", 1100, 1180, name="a-complete")
    _call(s, "browser", "filter", 170, "doFilter(request, response, chain)", b, f)
    _call(s, "filter", "store", 240, "acquire(key, fingerprint, ttl)", f, st)
    _call(s, "store", "redisstore", 310, "acquire(key, fingerprint, ttl)", st, rs)
    _call(s, "redisstore", "redis", 380, "setIfAbsent(key, fingerprint, ttl)", rs, rt,
          "ACQUIRED", 600)
    s.reply("redisstore", "store", 680, "Status.ACQUIRED", rs, st)
    s.reply("store", "filter", 740, "Status.ACQUIRED", st, f)
    _call(s, "filter", "controller", 800, "changeStatus(userId, targetStatus, reason)", f, c)
    s.reply("controller", "filter", 1030, "HTTP 200 Result", c, f)
    _call(s, "filter", "store", 1100, "complete(key, status, body, ttl)", f, a,
          "void", 1180)
    s.reply("filter", "browser", 1260, "200 Result + X-Request-Id", f, b)
    return s


def seq_web_normal():
    ll = [
        ("browser", "browser", "管理端页面", 180, False),
        ("rid", "requestIdFilter", "RequestIdFilter", 680, False),
        ("idem", "idempotencyFilter", "IdempotencyFilter", 1180, False),
        ("interceptor", "authInterceptor", "AuthInterceptor", 1680, False),
        ("controller", "userController", "UserController", 2180, False),
        ("handler", "exceptionHandler", "GlobalExceptionHandler", 2680, False),
        ("result", "result", "Result", 3140, False),
    ]
    s = _seq(
        "图 2-24  M11 管理端请求管线正常流（方法级）",
        "前置条件：请求路径命中 Controller，令牌有效，API 已登记且用户有权限。",
        "对应需求 FR-36、FR-37、FR-41；异常路径见 6.1 统一异常处理设计。",
        3560, 1460, ll,
    )
    b = s.activation("browser", 170, 1340, name="a-browser")
    r = s.activation("rid", 170, 1340, name="a-rid")
    im = s.activation("idem", 240, 1260, name="a-idem")
    it = s.activation("interceptor", 310, 1180, name="a-interceptor")
    c = s.activation("controller", 380, 1080, name="a-controller")
    res = s.activation("result", 460, 560, name="a-result")
    _call(s, "browser", "rid", 170, "doFilter(request, response, chain)", b, r)
    _call(s, "rid", "idem", 240, "doFilterInternal(request, response, chain)", r, im)
    _call(s, "idem", "interceptor", 310, "doFilter(request, response, chain)", im, it)
    _call(s, "interceptor", "controller", 380, "changeStatus(userId, targetStatus, reason)", it, c)
    _call(s, "controller", "result", 460, "Result.success(UserVO)", c, res)
    s.reply("controller", "interceptor", 640, "Result<UserVO>", c, it)
    s.reply("interceptor", "idem", 720, "afterCompletion(...)", it, im)
    s.reply("idem", "rid", 800, "response(X-Request-Id)", im, r)
    s.reply("rid", "browser", 880, "200 Result<UserVO>", r, b)
    return s




# ---------------------------------------------------------------------------
# M06 data permission class diagram + sequence diagrams
# ---------------------------------------------------------------------------

def class_data_permission():
    d = _canvas(
        "图 2-25 M06 数据权限核心类图",
        "以 DataPermissionService 为中心；功能权限通过后，按有效角色与数据范围做资源级联合判定。",
    )
    c = _box(d, "svc", 850, 620, 640, "DataPermissionService",
             ["- roleGrantRepository: RoleGrantRepository",
              "- roleDataScopeRepository: RoleDataScopeRepository",
              "- organizationRepository: OrganizationRepository",
              "- userAccountRepository: UserAccountRepository",
              "- clock: Clock"],
             ["+ authorize(Long, String, Long, Long, Long, Long): ResourceDecision",
              "+ getEffectiveDataScopes(Long, String): Set<RoleDataScope>",
              "- checkScope(RoleDataScope, ResourceContext): boolean"],
             "«application service»", "service")
    t1 = _box(d, "interceptor", 100, 110, 520, "AuthInterceptor",
              ["- decisionService: DecisionUseCase"],
              ["+ preHandle(HttpServletRequest, HttpServletResponse, Object): boolean"], "«boundary»", "caller")
    t2 = _box(d, "grant", 890, 110, 520, "RoleGrant",
              ["- userId: Long", "- roleId: Long", "- status: RoleGrantStatus",
               "- effectiveTime: Instant", "- expireTime: Instant"],
              ["+ isEffective(Instant): boolean"], "«domain entity»", "domain")
    t3 = _box(d, "scope", 1680, 110, 520, "RoleDataScope",
              ["- roleId: Long", "- scopeType: DataScopeType",
               "- orgId: Long", "- projectId: Long", "- status: String",
               "- expireTime: Instant"],
              ["+ isActive(Instant): boolean"], "«domain entity»", "domain")
    l = _box(d, "grepo", 100, 640, 520, "RoleGrantRepository",
             [], ["+ findByUserId(Long): List<RoleGrant>"],
             "«interface»", "interface")
    r = _box(d, "srepo", 1680, 640, 520, "RoleDataScopeRepository",
             [], ["+ findByRoleIds(Collection<Long>): List<RoleDataScope>"],
             "«interface»", "interface")
    b1 = _box(d, "orepo", 100, 1210, 520, "OrganizationRepository",
              [], ["+ findById(Long): Optional<Organization>",
                   "+ findByAncestorsPrefix(String): List<Organization>"],
              "«interface»", "interface")
    b2 = _box(d, "urepo", 890, 1210, 520, "UserAccountRepository",
              [], ["+ findById(Long): Optional<UserAccount>"],
              "«interface»", "interface")
    _grid(d, c, [t1, t2, t3], l, r, [b1, b2],
          ("roleGrantRepository", "roleDataScopeRepository",
           "organizationRepository", "userAccountRepository"))
    d.footer = (
        "本图仅展示核心类；DataScopeType（COMPANY/BRANCH/DEPT/PROJECT/SELF）、"
        "ResourceDecision、ResourceContext 见类说明表。所有属性配套标准 get 访问器。"
    )
    return d


def seq_data_permission_normal():
    ll = [
        ("interceptor", "authInterceptor", "AuthInterceptor", 180, False),
        ("decision", "decisionService", "DecisionService", 680, False),
        ("dataperm", "dataPermissionService", "DataPermissionService", 1180, False),
        ("grepo", "roleGrantRepository", "RoleGrantRepository", 1680, False),
        ("srepo", "roleDataScopeRepository", "RoleDataScopeRepository", 2180, False),
        ("orepo", "organizationRepository", "OrganizationRepository", 2680, False),
        ("urepo", "userAccountRepository", "UserAccountRepository", 3160, False),
    ]
    s = _seq(
        "图 2-26 M06 数据权限正常流（方法级）",
        "前置条件：功能权限已通过；目标组织/项目/用户在角色数据范围内。对应概设图 4-6 的 dataperm 调用。",
        "对应需求 FR-22～FR-26、NFR-03；异常路径见 2.11.4。",
        3560, 1680, ll,
    )
    i = s.activation("interceptor", 170, 1560, name="a-i")
    de = s.activation("decision", 170, 1500, name="a-de")
    dp = s.activation("dataperm", 240, 1440, name="a-dp")
    _call(s, "interceptor", "decision", 170, "authorize(userId, apiId, targetContext)", i, de)
    _call(s, "decision", "dataperm", 240, "authorize(userId, systemCode, apiId, orgId, projectId, targetUserId)", de, dp)
    a1 = s.activation("grepo", 330, 430, name="a-grants")
    _call(s, "dataperm", "grepo", 330, "findByUserId(userId)", dp, a1,
          "List<RoleGrant>(ACTIVE/有效)", 430)
    a2 = s.activation("srepo", 500, 610, name="a-scopes")
    _call(s, "dataperm", "srepo", 500, "findByRoleIds(roleIds)", dp, a2,
          "List<RoleDataScope>(有效)", 610)
    a3 = s.activation("orepo", 680, 790, name="a-org")
    _call(s, "dataperm", "orepo", 680, "findById(targetOrgId)", dp, a3,
          "Optional<Organization>", 790)
    a4 = s.activation("urepo", 860, 950, name="a-user")
    _call(s, "dataperm", "urepo", 860, "findById(targetUserId)", dp, a4,
          "Optional<UserAccount>", 950)
    s.reply("dataperm", "decision", 1070, "ResourceDecision(ALLOW, matchedScope)", dp, de)
    s.reply("decision", "interceptor", 1160, "true", de, i)
    s.note(200, 1270, 360, ["响应：200 放行"])
    return s


def seq_data_permission_exception():
    ll = [
        ("interceptor", "authInterceptor", "AuthInterceptor", 180, False),
        ("decision", "decisionService", "DecisionService", 720, False),
        ("dataperm", "dataPermissionService", "DataPermissionService", 1260, False),
        ("grepo", "roleGrantRepository", "RoleGrantRepository", 1800, False),
        ("srepo", "roleDataScopeRepository", "RoleDataScopeRepository", 2340, False),
    ]
    s = _seq(
        "图 2-27 M06 数据权限异常流：目标越界（方法级）",
        "异常场景：功能权限通过，但目标组织/项目/用户不在任何有效数据范围内。默认拒绝。",
        "对应需求 FR-22～FR-26、NFR-03；异常码 2007 NO_FUNCTION_PERM，HTTP 403。",
        2760, 1480, ll,
    )
    i = s.activation("interceptor", 170, 1360, name="a-i")
    de = s.activation("decision", 170, 1300, name="a-de")
    dp = s.activation("dataperm", 240, 1240, name="a-dp")
    _call(s, "interceptor", "decision", 170, "authorize(userId, apiId, targetContext)", i, de)
    _call(s, "decision", "dataperm", 240, "authorize(userId, systemCode, apiId, orgId, projectId, targetUserId)", de, dp)
    a1 = s.activation("grepo", 330, 430, name="a-grants")
    _call(s, "dataperm", "grepo", 330, "findByUserId(userId)", dp, a1,
          "List<RoleGrant>(ACTIVE)", 430)
    a2 = s.activation("srepo", 500, 620, name="a-scopes")
    _call(s, "dataperm", "srepo", 500, "findByRoleIds(roleIds)", dp, a2,
          "List<RoleDataScope>(无匹配)", 620)
    s.reply("dataperm", "decision", 800, "ResourceDecision(DENY, null)", dp, de)
    s.reply("decision", "interceptor", 900, "false", de, i)
    s.note(200, 1030, 380, ["响应：403 NO_FUNCTION_PERM"])
    return s


# ---------------------------------------------------------------------------
# render
# ---------------------------------------------------------------------------

CLASS_PAGES = (
    ("详设_类图_M01_认证", class_auth),
    ("详设_类图_M02_账号", class_account),
    ("详设_类图_M04_角色授权", class_role),
    ("详设_类图_M07_鉴权决策", class_decision),
    ("详设_类图_M03_组织", class_org),
    ("详设_类图_M05_权限目录", class_permission),
    ("详设_类图_M08_审计", class_audit),
    ("详设_类图_M09_加密", class_crypto),
    ("详设_类图_M10_缓存并发", class_cache),
    ("详设_类图_M11_接口适配", class_web),
    ("详设_类图_M06_数据权限", class_data_permission),
)

SEQUENCE_PAGES = (
    ("详设_时序_M01_登录正常", seq_auth_normal),
    ("详设_时序_M01_登录异常", seq_auth_exception),
    ("详设_时序_M02_状态变更正常", seq_account_normal),
    ("详设_时序_M02_封存异常", seq_account_exception),
    ("详设_时序_M04_授予正常", seq_role_normal),
    ("详设_时序_M04_互斥异常", seq_role_exception),
    ("详设_时序_M07_鉴权正常", seq_decision_normal),
    ("详设_时序_M07_鉴权异常", seq_decision_exception),
    ("详设_时序_M03_组织移动", seq_org_normal),
    ("详设_时序_M05_权限登记", seq_permission_normal),
    ("详设_时序_M08_日志查询导出", seq_audit_normal),
    ("详设_时序_M09_敏感字段加密", seq_crypto_normal),
    ("详设_时序_M10_幂等控制", seq_cache_normal),
    ("详设_时序_M11_请求管线", seq_web_normal),
    ("详设_时序_M06_数据权限正常", seq_data_permission_normal),
    ("详设_时序_M06_数据权限异常", seq_data_permission_exception),
)


def main() -> None:
    for stem, builder in CLASS_PAGES:
        diagram = builder()
        svg_path = OUT / f"{stem}.svg"
        png_path = OUT / f"{stem}.png"
        svg_path.write_text(class_svg(diagram), encoding="utf-8")
        if not svg_to_png(svg_path, png_path):
            raise SystemExit(f"PNG 渲染失败: {stem}")
        print(f"generated {stem}.svg / .png")

    for stem, builder in SEQUENCE_PAGES:
        sequence = builder()
        svg_path = OUT / f"{stem}.svg"
        png_path = OUT / f"{stem}.png"
        svg_path.write_text(sequence_svg(sequence), encoding="utf-8")
        if not svg_to_png(svg_path, png_path):
            raise SystemExit(f"PNG 渲染失败: {stem}")
        print(f"generated {stem}.svg / .png")


if __name__ == "__main__":
    main()
