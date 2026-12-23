/* 文件说明：自动化测试：验证RoleManagementUseCase相关行为与边界约束。 */

package com.polyauth.service.ddd.application.usecase;

import com.polyauth.service.ddd.application.command.CreateRoleCommand;
import com.polyauth.service.ddd.application.command.GrantRoleCommand;
import com.polyauth.service.ddd.application.command.UpdateRoleCommand;
import com.polyauth.service.ddd.application.exception.ApplicationErrorCode;
import com.polyauth.service.ddd.application.exception.UseCaseException;
import com.polyauth.service.ddd.application.port.AuditTrail;
import com.polyauth.service.ddd.domain.model.AccountStatus;
import com.polyauth.service.ddd.domain.model.Role;
import com.polyauth.service.ddd.domain.model.RoleGrant;
import com.polyauth.service.ddd.domain.model.RoleStatus;
import com.polyauth.service.ddd.domain.model.RoleType;
import com.polyauth.service.ddd.domain.model.UserAccount;
import com.polyauth.service.ddd.domain.repository.RoleGrantRepository;
import com.polyauth.service.ddd.domain.repository.RolePermissionRepository;
import com.polyauth.service.ddd.domain.repository.RoleRepository;
import com.polyauth.service.ddd.domain.repository.UserAccountRepository;
import com.polyauth.service.ddd.domain.repository.PermissionCatalogRepository;
import com.polyauth.service.ddd.domain.repository.RoleExclusionRepository;
import com.polyauth.service.ddd.domain.model.OperationAction;
import com.polyauth.service.ddd.domain.model.RoleExclusion;
import com.polyauth.service.ddd.domain.model.RolePermissionGrant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RoleManagementUseCaseTest {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-11-22T12:00:00Z"), ZoneOffset.UTC);

    private InMemoryRoleRepository roles;
    private InMemoryRoleGrantRepository grants;
    private InMemoryUserAccountRepository users;
    private InMemoryRolePermissionRepository rolePermissions;
    private PermissionAccessUseCase permissionAccessUseCase;
    private com.polyauth.infrastructure.persistence.constraint.RelationConstraintStore constraintStore;
    private RoleManagementUseCase useCase;

    /**
     * 初始化每个测试所需的公共对象、夹具和依赖。
     */
    @BeforeEach
    void setUp() {
        roles = new InMemoryRoleRepository();
        grants = new InMemoryRoleGrantRepository();
        users = new InMemoryUserAccountRepository();
        rolePermissions = new InMemoryRolePermissionRepository();
        permissionAccessUseCase = org.mockito.Mockito.mock(PermissionAccessUseCase.class);
        constraintStore = org.mockito.Mockito.mock(
                com.polyauth.infrastructure.persistence.constraint.RelationConstraintStore.class);
        org.mockito.Mockito.when(constraintStore.loadFacts(
                        org.mockito.ArgumentMatchers.any()))
                .thenReturn(java.util.List.of());
        com.polyauth.service.functional.constraint.ConstraintChecker constraintChecker =
                new com.polyauth.service.functional.constraint.ConstraintChecker(
                        new com.polyauth.service.functional.constraint.ConstraintEngine(
                                java.util.List.of(
                                        new com.polyauth.service.functional.constraint.CardinalityConstraintRule(),
                                        new com.polyauth.service.functional.constraint.MutualExclusionConstraintRule(),
                                        new com.polyauth.service.functional.constraint.CoexistenceConstraintRule())),
                        constraintStore);
        useCase = new RoleManagementUseCase(
                roles, users, grants, rolePermissions,
                new EmptyPermissionCatalogRepository(), new EmptyRoleExclusionRepository(),
                permissionAccessUseCase, new NoOpAuditTrail(), constraintChecker, CLOCK);
    }

    /**
     * 验证“rejectsDuplicateRoleCode”所描述的业务场景。
     */
    @Test
    void rejectsDuplicateRoleCode() {
        roles.save(Role.create("AUDITOR", "审计员", RoleType.FUNC, null, List.of(), 1L, now()));

        assertThatThrownBy(() -> useCase.createRole(
                new CreateRoleCommand("AUDITOR", "第二审计员", "FUNC", null, List.of(), 1L)))
                .isInstanceOf(UseCaseException.class)
                .extracting(error -> ((UseCaseException) error).errorCode())
                .isEqualTo(ApplicationErrorCode.RESOURCE_DUPLICATE);
    }

    /**
     * 验证“rejectsCycleWhenChangingParent”所描述的业务场景。
     */
    @Test
    void rejectsCycleWhenChangingParent() {
        Role child = roles.save(Role.create(
                "CHILD", "子角色", RoleType.FUNC, null, List.of(), 1L, now()));
        Role parent = roles.save(Role.create(
                "PARENT", "父角色", RoleType.FUNC, null, child.id(), 1L, now()));

        assertThatThrownBy(() -> useCase.updateRole(new UpdateRoleCommand(
                child.id(), "子角色", null, "ACTIVE", parent.id(), 1L)))
                .isInstanceOf(UseCaseException.class)
                .extracting(error -> ((UseCaseException) error).errorCode())
                .isEqualTo(ApplicationErrorCode.ROLE_INHERIT_CYCLE);
    }

    /**
     * 验证“grantsRoleToActiveUserAndRole”所描述的业务场景。
     */
    @Test
    void grantsRoleToActiveUserAndRole() {
        Role role = roles.save(Role.create(
                "AUDITOR", "审计员", RoleType.FUNC, null, List.of(), 1L, now()));
        users.save(UserAccount.restore(
                5L, "zhangsan", "hash", "cipher", AccountStatus.NORMAL,
                false, now(), now(), 0L));

        RoleGrant grant = useCase.grantRole(
                new GrantRoleCommand(5L, role.id(), null, 1L, "临时审计"));

        assertThat(grant.status().name()).isEqualTo("ACTIVE");
        assertThat(grants.findByUserIdAndRoleId(5L, role.id())).contains(grant);
    }

    @Test
    @DisplayName("回收共现角色时自动级联回收同组剩余角色")
    void revokeCascadesCoexistingRoles() {
        Role roleA = roles.save(Role.create(
                "COEXIST_A", "共现甲", RoleType.FUNC, null, List.of(), 1L, now()));
        Role roleB = roles.save(Role.create(
                "COEXIST_B", "共现乙", RoleType.FUNC, null, List.of(), 1L, now()));
        users.save(UserAccount.restore(
                5L, "zhangsan", "hash", "cipher", AccountStatus.NORMAL,
                false, now(), now(), 0L));
        useCase.grantRole(new GrantRoleCommand(5L, roleA.id(), null, 1L, "共现授权"));
        useCase.grantRole(new GrantRoleCommand(5L, roleB.id(), null, 1L, "共现授权"));
        org.mockito.Mockito.when(constraintStore.loadFacts(
                        com.polyauth.service.functional.constraint.RelationScope.USER_ROLE))
                .thenReturn(List.of(new com.polyauth.service.functional.constraint.ConstraintFact(
                        99L,
                        com.polyauth.service.functional.constraint.ConstraintType.COEXISTENCE,
                        com.polyauth.service.functional.constraint.RelationScope.USER_ROLE,
                        null,
                        List.of(roleA.id(), roleB.id()),
                        null, null, true, "测试与测试2共现")));

        useCase.revokeRole(5L, roleB.id(), 1L);

        assertThat(grants.findByUserIdAndRoleId(5L, roleA.id()).orElseThrow().status())
                .isEqualTo(com.polyauth.service.ddd.domain.model.RoleGrantStatus.REVOKED);
        assertThat(grants.findByUserIdAndRoleId(5L, roleB.id()).orElseThrow().status())
                .isEqualTo(com.polyauth.service.ddd.domain.model.RoleGrantStatus.REVOKED);
    }

    /**
     * 验证 DDD 策略下授予角色不因操作人未持有目标角色权限而抛 403。
     */
    @Test
    @DisplayName("FR-14 DDD 策略允许授予超出操作人自身权限集合的角色")
    void grantsRoleEvenWhenOperatorLacksRolePermissions() {
        Role role = roles.save(Role.create(
                "COURSE_TEACHER", "课程教师", RoleType.FUNC, null, List.of(), 1L, now()));
        rolePermissions.bind(role.id(), 40001L, OperationAction.ALL, 1L);
        users.save(UserAccount.restore(
                5L, "004", "hash", "cipher", AccountStatus.NORMAL,
                false, now(), now(), 0L));
        org.mockito.Mockito.when(permissionAccessUseCase.permissions(9L, "ADMIN"))
                .thenReturn(java.util.Set.of());

        RoleGrant grant = useCase.grantRole(
                new GrantRoleCommand(5L, role.id(), null, 9L, "跨系统授权"));

        assertThat(grant.status().name()).isEqualTo("ACTIVE");
        assertThat(grants.findByUserIdAndRoleId(5L, role.id())).contains(grant);
    }

    /**
     * 验证“rejectsExpiryThatIsNotAfterCurrentTime”所描述的业务场景。
     */
    @Test
    void rejectsExpiryThatIsNotAfterCurrentTime() {
        Role role = roles.save(Role.create(
                "AUDITOR", "审计员", RoleType.FUNC, null, List.of(), 1L, now()));
        users.save(UserAccount.restore(
                5L, "zhangsan", "hash", "cipher", AccountStatus.NORMAL,
                false, now(), now(), 0L));

        assertThatThrownBy(() -> useCase.grantRole(
                new GrantRoleCommand(5L, role.id(), CLOCK.instant(), 1L, null)))
                .isInstanceOf(UseCaseException.class)
                .extracting(error -> ((UseCaseException) error).errorCode())
                .isEqualTo(ApplicationErrorCode.PARAM_INVALID);
    }

    /**
     * 验证删除角色会清理权限绑定与互斥关系并从仓储移除。
     */
    @Test
    void deleteRoleSoftDeletesAndCleansRelations() {
        Role role = roles.save(Role.create(
                "TEMP_DEL", "待删角色", RoleType.FUNC, null, List.of(), 1L, now()));
        rolePermissions.bind(role.id(), 10009L, OperationAction.VIEW, 1L);

        useCase.deleteRole(role.id(), 1L);

        assertThat(roles.findById(role.id())).isEmpty();
        assertThat(rolePermissions.findByRoleId(role.id())).isEmpty();
    }

    /**
     * 验证角色仍被授予有效用户时拒绝删除。
     */
    @Test
    void deleteRoleRejectsActiveAssignment() {
        Role role = roles.save(Role.create(
                "TEMP_ASSIGNED", "已分配角色", RoleType.FUNC, null, List.of(), 1L, now()));
        grants.save(RoleGrant.grant(5L, role.id(), CLOCK.instant(), null, 1L, null,
                CLOCK.instant()));

        assertThatThrownBy(() -> useCase.deleteRole(role.id(), 1L))
                .isInstanceOf(UseCaseException.class)
                .extracting(error -> ((UseCaseException) error).errorCode())
                .isEqualTo(ApplicationErrorCode.PARAM_INVALID);
        assertThat(roles.findById(role.id())).isPresent();
    }

    /**
     * 验证内置超级管理员角色不可被删除。
     */
    @Test
    void deleteRoleRejectsSuperAdmin() {
        Role role = roles.save(Role.create(
                "SUPER_ADMIN", "超级管理员", RoleType.FUNC, null, List.of(), 1L, now()));

        assertThatThrownBy(() -> useCase.deleteRole(role.id(), 1L))
                .isInstanceOf(UseCaseException.class)
                .extracting(error -> ((UseCaseException) error).errorCode())
                .isEqualTo(ApplicationErrorCode.PARAM_INVALID);
    }

    /**
     * 验证 DDD 授予角色时触发用户-角色共现约束拒绝，且不写入授权。
     */
    @Test
    @DisplayName("R15 授予角色违反用户-角色共现约束时拒绝")
    void grantRoleRejectsUserRoleCoexistenceConstraint() {
        Role roleA = roles.save(Role.create(
                "ROLE_A", "角色A", RoleType.FUNC, null, List.of(), 1L, now()));
        Role roleB = roles.save(Role.create(
                "ROLE_B", "角色B", RoleType.FUNC, null, List.of(), 1L, now()));
        users.save(UserAccount.restore(
                5L, "zhangsan", "hash", "cipher", AccountStatus.NORMAL,
                false, now(), now(), 0L));
        org.mockito.Mockito.when(constraintStore.loadFacts(
                        com.polyauth.service.functional.constraint.RelationScope.USER_ROLE))
                .thenReturn(List.of(new com.polyauth.service.functional.constraint.ConstraintFact(
                        1L,
                        com.polyauth.service.functional.constraint.ConstraintType.COEXISTENCE,
                        com.polyauth.service.functional.constraint.RelationScope.USER_ROLE,
                        null, List.of(roleA.id(), roleB.id()), null, null, true, null)));

        assertThatThrownBy(() -> useCase.grantRole(
                new GrantRoleCommand(5L, roleA.id(), null, 1L, null)))
                .isInstanceOf(UseCaseException.class)
                .hasMessageContaining("角色「角色B」")
                .hasMessageNotContaining(String.valueOf(roleB.id()))
                .extracting(error -> ((UseCaseException) error).errorCode())
                .isEqualTo(ApplicationErrorCode.RELATION_CONSTRAINT_VIOLATION);
        assertThat(grants.findByRoleId(roleA.id())).isEmpty();
    }

    /**
     * 验证 DDD 批量授予时共现约束按完整集合一次性求值，两个角色可同时授予。
     */
    @Test
    @DisplayName("R15 批量授予按完整集合校验共现约束并同时写入")
    void grantRolesAcceptsCoexistenceWhenAllRolesProposed() {
        Role roleA = roles.save(Role.create(
                "ROLE_CO_A", "共现角色A", RoleType.FUNC, null, List.of(), 1L, now()));
        Role roleB = roles.save(Role.create(
                "ROLE_CO_B", "共现角色B", RoleType.FUNC, null, List.of(), 1L, now()));
        users.save(UserAccount.restore(
                5L, "zhangsan", "hash", "cipher", AccountStatus.NORMAL,
                false, now(), now(), 0L));
        org.mockito.Mockito.when(constraintStore.loadFacts(
                        com.polyauth.service.functional.constraint.RelationScope.USER_ROLE))
                .thenReturn(List.of(new com.polyauth.service.functional.constraint.ConstraintFact(
                        1L,
                        com.polyauth.service.functional.constraint.ConstraintType.COEXISTENCE,
                        com.polyauth.service.functional.constraint.RelationScope.USER_ROLE,
                        null, List.of(roleA.id(), roleB.id()), null, null, true, null)));

        List<RoleGrant> granted = useCase.grantRoles(
                5L, List.of(roleA.id(), roleB.id()), null, 1L, "批量共现授予");

        assertThat(granted).hasSize(2);
        assertThat(grants.findByUserId(5L)).hasSize(2)
                .allMatch(grant -> grant.status().name().equals("ACTIVE"));
    }

    /**
     * 验证 DDD 角色绑定权限时触发角色-权限共现约束拒绝，且不写入绑定。
     */
    @Test
    @DisplayName("R15 角色绑定权限违反角色-权限共现约束时拒绝")
    void bindPermissionsRejectsRolePermissionCoexistenceConstraint() {
        Role role = roles.save(Role.create(
                "ROLE_PERM", "权限角色", RoleType.FUNC, null, List.of(), 1L, now()));
        org.mockito.Mockito.when(constraintStore.loadFacts(
                        com.polyauth.service.functional.constraint.RelationScope.ROLE_PERMISSION))
                .thenReturn(List.of(new com.polyauth.service.functional.constraint.ConstraintFact(
                        2L,
                        com.polyauth.service.functional.constraint.ConstraintType.COEXISTENCE,
                        com.polyauth.service.functional.constraint.RelationScope.ROLE_PERMISSION,
                        null, List.of(100L, 101L), null, null, true, null)));

        assertThatThrownBy(() -> useCase.bindPermissions(
                role.id(), List.of(100L), "VIEW", 1L))
                .isInstanceOf(UseCaseException.class)
                .extracting(error -> ((UseCaseException) error).errorCode())
                .isEqualTo(ApplicationErrorCode.RELATION_CONSTRAINT_VIOLATION);
        assertThat(rolePermissions.findByRoleId(role.id())).isEmpty();
    }

    /**
     * 验证 DDD 授予角色达到基数上限边界时仍可放行。
     */
    @Test
    @DisplayName("R15 用户角色数量恰好等于基数上限时放行")
    void grantRoleAcceptsExactCardinalityBoundary() {
        Role role = roles.save(Role.create(
                "ROLE_LIMIT", "边界角色", RoleType.FUNC, null, List.of(), 1L, now()));
        users.save(UserAccount.restore(
                5L, "zhangsan", "hash", "cipher", AccountStatus.NORMAL,
                false, now(), now(), 0L));
        org.mockito.Mockito.when(constraintStore.loadFacts(
                        com.polyauth.service.functional.constraint.RelationScope.USER_ROLE))
                .thenReturn(List.of(new com.polyauth.service.functional.constraint.ConstraintFact(
                        3L,
                        com.polyauth.service.functional.constraint.ConstraintType.CARDINALITY,
                        com.polyauth.service.functional.constraint.RelationScope.USER_ROLE,
                        null, List.of(), null, 1, true, null)));

        RoleGrant grant = useCase.grantRole(
                new GrantRoleCommand(5L, role.id(), null, 1L, null));

        assertThat(grant.status().name()).isEqualTo("ACTIVE");
    }

    /**
     * 验证删除不存在的角色返回 404 资源不存在。
     */
    @Test
    void deleteRoleRejectsMissingRole() {
        assertThatThrownBy(() -> useCase.deleteRole(404L, 1L))
                .isInstanceOf(UseCaseException.class)
                .extracting(error -> ((UseCaseException) error).errorCode())
                .isEqualTo(ApplicationErrorCode.RESOURCE_NOT_FOUND);
    }

    /**
     * 验证“now”所描述的业务场景。
     */
    private static LocalDateTime now() {
        return LocalDateTime.ofInstant(CLOCK.instant(), Clock.systemDefaultZone().getZone());
    }

    private static final class InMemoryRoleRepository implements RoleRepository {

        private final AtomicLong sequence = new AtomicLong();
        private final Map<Long, Role> data = new HashMap<>();

        /**
         * 查找符合条件的业务对象。
         */
        @Override
        public Optional<Role> findById(Long roleId) {
            return Optional.ofNullable(data.get(roleId));
        }

        /**
         * 查找符合条件的业务对象。
         */
        @Override
        public Optional<Role> findByCode(String roleCode) {
            return data.values().stream()
                    .filter(role -> role.roleCode().equals(roleCode))
                    .findFirst();
        }

        /**
         * 查找全部。
         */
        @Override
        public List<Role> findAll() {
            return new ArrayList<>(data.values());
        }

        /**
         * 保存目标数据并返回持久化结果。
         */
        @Override
        public Role save(Role role) {
            Long id = role.id() == null ? sequence.incrementAndGet() : role.id();
            Role restored = Role.restore(id, role.roleCode(), role.roleName(), role.roleType(),
                    role.parentId(), role.status(), role.description(), role.createdAt(),
                    role.updatedAt(), role.version(), role.createdBy(), role.updatedBy());
            data.put(id, restored);
            return restored;
        }

        /**
         * 删除目标对象或解除对应关系。
         */
        @Override
        public void delete(Long roleId, Long operatorId, LocalDateTime now) {
            data.remove(roleId);
        }
    }

    private static final class InMemoryUserAccountRepository implements UserAccountRepository {

        private final Map<Long, UserAccount> data = new HashMap<>();

        /**
         * 查找符合条件的业务对象。
         */
        @Override
        public Optional<UserAccount> findById(Long userId) {
            return Optional.ofNullable(data.get(userId));
        }

        /**
         * 查找符合条件的业务对象。
         */
        @Override
        public Optional<UserAccount> findByUserNo(String userNo) {
            return data.values().stream()
                    .filter(user -> user.userNo().equals(userNo))
                    .findFirst();
        }

        /**
         * 保存目标数据并返回持久化结果。
         */
        @Override
        public UserAccount save(UserAccount user) {
            data.put(user.id(), user);
            return user;
        }

        /**
         * 查找页面。
         */
        @Override
        public com.polyauth.service.ddd.domain.model.DomainPage<UserAccount> findPage(
                int page, int pageSize, Long orgId, String accountStatus) {
            return new com.polyauth.service.ddd.domain.model.DomainPage<>(
                    data.size(), page, pageSize, new ArrayList<>(data.values()));
        }

        /**
         * 查找符合条件的业务对象。
         */
        @Override
        public List<UserAccount> findByOrgId(Long orgId) {
            return data.values().stream()
                    .filter(user -> java.util.Objects.equals(user.orgId(), orgId))
                    .toList();
        }
    }

    private static final class InMemoryRoleGrantRepository implements RoleGrantRepository {

        private final AtomicLong sequence = new AtomicLong();
        private final List<RoleGrant> data = new ArrayList<>();

        /**
         * 查找符合条件的业务对象。
         */
        @Override
        public Optional<RoleGrant> findByUserIdAndRoleId(Long userId, Long roleId) {
            return data.stream()
                    .filter(grant -> grant.userId().equals(userId)
                            && grant.roleId().equals(roleId))
                    .findFirst();
        }

        /**
         * 查找符合条件的业务对象。
         */
        @Override
        public List<RoleGrant> findByUserId(Long userId) {
            return data.stream().filter(grant -> grant.userId().equals(userId)).toList();
        }

        /**
         * 查找符合条件的业务对象。
         */
        @Override
        public List<RoleGrant> findByRoleId(Long roleId) {
            return data.stream().filter(grant -> grant.roleId().equals(roleId)).toList();
        }

        /**
         * 保存目标数据并返回持久化结果。
         */
        @Override
        public RoleGrant save(RoleGrant grant) {
            if (grant.id() != null) {
                data.removeIf(item -> item.id().equals(grant.id()));
            }
            Long id = grant.id() == null ? sequence.incrementAndGet() : grant.id();
            RoleGrant restored = RoleGrant.restore(id, grant.userId(), grant.roleId(),
                    grant.effectiveTime(), grant.expireTime(), grant.grantBy(), grant.reason(),
                    grant.createdAt(), grant.updatedAt(), grant.revokedAt(), grant.status(),
                    grant.version());
            data.add(restored);
            return restored;
        }
    }

    private static final class InMemoryRolePermissionRepository implements RolePermissionRepository {

        private final List<RolePermissionGrant> data = new ArrayList<>();

        /**
         * 查找符合条件的业务对象。
         */
        @Override
        public List<RolePermissionGrant> findByRoleId(Long roleId) {
            return data.stream().filter(item -> item.roleId().equals(roleId)).toList();
        }

        /**
         * 查找符合条件的业务对象。
         */
        @Override
        public List<RolePermissionGrant> findByRoleIds(
                java.util.Collection<Long> roleIds) {
            return data.stream().filter(item -> roleIds.contains(item.roleId())).toList();
        }

        /**
         * 绑定并返回处理结果。
         */
        @Override
        public void bind(Long roleId, Long permissionId,
                         OperationAction allowedAction,
                         Long operatorId) {
            data.add(new RolePermissionGrant(roleId, permissionId, allowedAction));
        }

        /**
         * 解绑并返回处理结果。
         */
        @Override
        public void unbind(Long roleId, Long permissionId) {
            data.removeIf(item -> item.roleId().equals(roleId)
                    && item.permissionId().equals(permissionId));
        }
    }

    private static final class EmptyPermissionCatalogRepository implements PermissionCatalogRepository {

        /**
         * 查找符合条件的业务对象。
         */
        @Override
        public Optional<com.polyauth.service.ddd.domain.model.PermissionFact> findFact(Long permissionId) {
            return Optional.empty();
        }

        /**
         * 查找符合条件的业务对象。
         */
        @Override
        public List<com.polyauth.service.ddd.domain.model.PermissionFact> findFacts(
                java.util.Collection<Long> permissionIds) {
            return permissionIds.stream()
                    .map(id -> new com.polyauth.service.ddd.domain.model.PermissionFact(
                            id, "ADMIN", OperationAction.ALL, true))
                    .toList();
        }

        /**
         * 查找符合条件的业务对象。
         */
        @Override
        public List<com.polyauth.service.ddd.domain.model.PermissionFact> findViewFacts(
                String systemCode) {
            return List.of();
        }
    }

    private static final class EmptyRoleExclusionRepository
            implements RoleExclusionRepository {

        /**
         * 查找符合条件的业务对象。
         */
        @Override
        public Optional<RoleExclusion> findPair(Long firstRoleId, Long secondRoleId) {
            return Optional.empty();
        }

        /**
         * 查找符合条件的业务对象。
         */
        @Override
        public List<RoleExclusion> findByRole(Long roleId) {
            return List.of();
        }

        /**
         * 保存目标数据并返回持久化结果。
         */
        @Override
        public RoleExclusion save(RoleExclusion exclusion) {
            return exclusion;
        }

        /**
         * 删除目标对象或解除对应关系。
         */
        @Override
        public void delete(Long exclusionId) {
        }
    }

    private static final class NoOpAuditTrail implements AuditTrail {

        /**
         * 封装与记录登录相关的辅助处理能力。
         */
        @Override
        public void recordLogin(Long userId, String userNo, String systemCode,
                                boolean success, String error, String clientIp,
                                String requestId) {
        }

        /**
         * 封装与记录请求相关的辅助处理能力。
         */
        @Override
        public void recordRequest(Long userId, String userNo, String systemCode,
                                  String action, String target, String clientIp,
                                  boolean success, String error, String requestId) {
        }

        /**
         * 封装与记录权限变更相关的辅助处理能力。
         */
        @Override
        public void recordPermissionChange(Long operatorId, String systemCode,
                                           String action, String target,
                                           Object before, Object after) {
        }
    }
}
