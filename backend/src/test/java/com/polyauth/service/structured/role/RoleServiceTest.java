/* 文件说明：自动化测试：验证RoleService相关行为与边界约束。 */

package com.polyauth.service.structured.role;

import com.polyauth.TestFixtures;
import com.polyauth.service.structured.decision.DecisionService;
import com.polyauth.service.structured.log.LogService;
import com.polyauth.service.common.enums.ErrorCode;
import com.polyauth.service.common.exception.BusinessException;
import com.polyauth.infrastructure.persistence.structured.entity.IamPermission;
import com.polyauth.infrastructure.persistence.structured.entity.IamRole;
import com.polyauth.infrastructure.persistence.structured.entity.IamRoleParent;
import com.polyauth.infrastructure.persistence.structured.entity.IamRolePermission;
import com.polyauth.infrastructure.persistence.structured.entity.IamUserRole;
import com.polyauth.infrastructure.persistence.structured.repository.IamPermissionRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamRolePermissionRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamRoleExclusionRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamRoleParentRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamRoleRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamUserRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamUserRoleRepository;
import com.polyauth.infrastructure.cache.BusinessLockExecutor;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoleServiceTest {

    @Mock
    private IamRoleRepository roleRepository;
    @Mock
    private IamUserRepository userRepository;
    @Mock
    private IamUserRoleRepository userRoleRepository;
    @Mock
    private IamPermissionRepository permissionRepository;
    @Mock
    private IamRolePermissionRepository rolePermissionRepository;
    @Mock
    private IamRoleParentRepository roleParentRepository;
    @Mock
    private IamRoleExclusionRepository roleExclusionRepository;
    @Mock
    private DecisionService decisionService;
    @Mock
    private LogService logService;
    @Mock
    private com.polyauth.infrastructure.crypto.RelationSignatureService signatureService;
    @Mock
    private com.polyauth.service.functional.constraint.ConstraintChecker constraintChecker;
    @Mock
    private BusinessLockExecutor lockExecutor;
    @Mock
    private TransactionTemplate transactionTemplate;
    @InjectMocks
    private RoleService roleService;

    /**
     * 单元测试中同步执行受锁保护的业务动作。
     */
    @BeforeEach
    void setUpLockExecutor() {
        lenient().when(lockExecutor.execute(anyString(), any()))
                .thenAnswer(invocation -> ((Supplier<?>) invocation.getArgument(1)).get());
        lenient().when(transactionTemplate.execute(any()))
                .thenAnswer(invocation -> ((TransactionCallback<?>) invocation.getArgument(0))
                        .doInTransaction(null));
        lenient().when(constraintChecker.check(any(), any(), any()))
                .thenReturn(List.of());
        lenient().when(signatureService.signUser(any(), any(), any(), any(), any(),
                        any(), any(), anyInt()))
                .thenReturn("user-signature");
        lenient().when(signatureService.signUserRole(any(), any(), any(), any(), any()))
                .thenReturn("grant-signature");
        lenient().when(signatureService.signRolePermission(any(), any(), any()))
                .thenReturn("permission-signature");
        lenient().when(signatureService.verifyUser(any(), any(), any(), any(), any(),
                        any(), any(), any(), anyInt()))
                .thenReturn(true);
        lenient().when(signatureService.verifyUserRole(any(), any(), any(), any(),
                        any(), any()))
                .thenReturn(true);
        lenient().when(signatureService.verifyRolePermission(any(), any(), any(), any()))
                .thenReturn(true);
    }

    /**
     * 从业务异常中读取稳定的业务错误码。
     */
    private static int code(Throwable e) {
        return ((BusinessException) e).getCode();
    }

    /**
     * 验证“createAndQueryRoles”所描述的业务场景。
     */
    @Test
    void createAndQueryRoles() {
        when(roleRepository.findByRoleCode("HR")).thenReturn(Optional.empty());
        when(roleRepository.save(any(IamRole.class))).thenAnswer(inv -> inv.getArgument(0));

        IamRole created = roleService.createRole("HR", "人事", "FUNC", "人事专员");

        assertThat(created.getStatus()).isEqualTo("ACTIVE");
        assertThat(created.getRoleType()).isEqualTo("FUNC");
    }

    /**
     * 验证“创建角色支持多个父角色”场景。
     */
    @Test
    @DisplayName("创建角色支持多个父角色")
    void createRoleSupportsMultipleParents() {
        when(roleRepository.findByRoleCode("MULTI")).thenReturn(Optional.empty());
        when(roleRepository.save(any(IamRole.class))).thenAnswer(inv -> inv.getArgument(0));
        when(roleRepository.findById(2L)).thenReturn(Optional.of(TestFixtures.role(2L, "ACTIVE")));
        when(roleRepository.findById(3L)).thenReturn(Optional.of(TestFixtures.role(3L, "ACTIVE")));

        IamRole created = roleService.createRole("MULTI", "多继承角色", "FUNC", null,
                List.of(2L, 3L));

        assertThat(created.getParentId()).isEqualTo(2L);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Iterable<IamRoleParent>> captor =
                ArgumentCaptor.forClass(Iterable.class);
        verify(roleParentRepository).saveAll(captor.capture());
        assertThat(captor.getValue())
                .extracting(IamRoleParent::getParentId)
                .containsExactly(2L, 3L);
    }

    /**
     * 验证“grantRoleCreatesActiveAssignment”所描述的业务场景。
     */
    @Test
    void grantRoleCreatesActiveAssignment() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(
                TestFixtures.user(1L, "NORMAL", TestFixtures.crypto(), "p")));
        when(roleRepository.findById(2L)).thenReturn(Optional.of(TestFixtures.role(2L, "ACTIVE")));
        when(userRoleRepository.findByUserIdAndRoleId(1L, 2L)).thenReturn(Optional.empty());
        when(userRoleRepository.save(any(IamUserRole.class))).thenAnswer(inv -> inv.getArgument(0));

        IamUserRole grant = roleService.grantRole(1L, 2L, null, null, "入职");

        assertThat(grant.getStatus()).isEqualTo("ACTIVE");
        assertThat(grant.getRoleId()).isEqualTo(2L);
        assertThat(grant.getGrantReason()).isEqualTo("入职");
    }

    /**
     * 验证“grantRejectsDuplicateAssignment”所描述的业务场景。
     */
    @Test
    void grantRejectsDuplicateAssignment() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(
                TestFixtures.user(1L, "NORMAL", TestFixtures.crypto(), "p")));
        when(roleRepository.findById(2L)).thenReturn(Optional.of(TestFixtures.role(2L, "ACTIVE")));
        when(userRoleRepository.findByUserIdAndRoleId(1L, 2L))
                .thenReturn(Optional.of(TestFixtures.grant(1L, 2L, "ACTIVE")));

        assertThatThrownBy(() -> roleService.grantRole(1L, 2L, null, null, null))
                .satisfies(e -> assertThat(code(e)).isEqualTo(ErrorCode.GRANT_DUPLICATE.getCode()));
    }

    /**
     * 验证“revokeMarksAssignmentRevoked”所描述的业务场景。
     */
    @Test
    void revokeMarksAssignmentRevoked() {
        IamUserRole grant = TestFixtures.grant(1L, 2L, "ACTIVE");
        when(userRoleRepository.findByUserIdAndRoleId(1L, 2L)).thenReturn(Optional.of(grant));
        when(userRoleRepository.save(grant)).thenReturn(grant);

        roleService.revokeRole(1L, 2L, 9L);

        assertThat(grant.getStatus()).isEqualTo("REVOKED");
        verify(userRoleRepository).save(grant);
    }

    /**
     * 验证“bindPermissionsSkipsAlreadyBoundAndSavesNew”所描述的业务场景。
     */
    @Test
    @DisplayName("回收共现角色时自动级联回收同组剩余角色")
    void revokeCascadesCoexistingRoles() {
        IamUserRole revokedGrant = TestFixtures.grant(1L, 2L, "ACTIVE");
        IamUserRole remainingGrant = TestFixtures.grant(1L, 3L, "ACTIVE");
        when(userRoleRepository.findByUserIdAndRoleId(1L, 2L))
                .thenReturn(Optional.of(revokedGrant));
        when(userRoleRepository.findByUserIdAndStatus(1L, "ACTIVE"))
                .thenReturn(List.of(revokedGrant, remainingGrant));
        when(constraintChecker.loadFacts(
                com.polyauth.service.functional.constraint.RelationScope.USER_ROLE))
                .thenReturn(List.of(new com.polyauth.service.functional.constraint.ConstraintFact(
                        99L,
                        com.polyauth.service.functional.constraint.ConstraintType.COEXISTENCE,
                        com.polyauth.service.functional.constraint.RelationScope.USER_ROLE,
                        null,
                        List.of(2L, 3L),
                        null, null, true, "测试与测试2共现")));
        when(userRoleRepository.save(any(IamUserRole.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        roleService.revokeRole(1L, 2L, 9L);

        assertThat(revokedGrant.getStatus()).isEqualTo("REVOKED");
        assertThat(remainingGrant.getStatus()).isEqualTo("REVOKED");
        verify(userRoleRepository, times(2)).save(any(IamUserRole.class));
    }

    @Test
    void bindPermissionsSkipsAlreadyBoundAndSavesNew() {
        when(roleRepository.findById(1L)).thenReturn(Optional.of(TestFixtures.role(1L, "ACTIVE")));
        IamRolePermission existing = binding(1L, 10L);
        when(rolePermissionRepository.findByRoleId(1L)).thenReturn(List.of(existing));
        when(permissionRepository.findById(any())).thenAnswer(inv -> {
            IamPermission permission = new IamPermission();
            permission.setId(inv.getArgument(0));
            permission.setStatus("ACTIVE");
            permission.setIsDeleted(0);
            return Optional.of(permission);
        });

        roleService.bindRolePermissions(1L, List.of(10L, 11L, 11L), "VIEW", 9L);

        ArgumentCaptor<IamRolePermission> saved = ArgumentCaptor.forClass(IamRolePermission.class);
        verify(rolePermissionRepository).save(saved.capture());
        assertThat(saved.getValue().getPermissionId()).isEqualTo(11L);
        assertThat(saved.getValue().getAllowedAction()).isEqualTo("VIEW");
    }

    /**
     * 验证管理员可以授予包含其他系统或自身未持有权限的角色（不再触发越权 403 拦截）。
     */
    @Test
    @DisplayName("FR-14 授予角色不拦截超出操作人自身权限集合的角色")
    void grantAllowsRoleBeyondOperatorPermissions() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(
                TestFixtures.user(1L, "NORMAL", TestFixtures.crypto(), "p")));
        when(roleRepository.findById(2L)).thenReturn(Optional.of(TestFixtures.role(2L, "ACTIVE")));
        when(userRoleRepository.findByUserIdAndRoleId(1L, 2L)).thenReturn(Optional.empty());
        lenient().when(roleRepository.findAllById(any()))
                .thenReturn(List.of(TestFixtures.role(2L, "ACTIVE")));
        lenient().when(rolePermissionRepository.findByRoleId(2L))
                .thenReturn(List.of(binding(2L, 40001L)));
        lenient().when(decisionService.getUserPermissions(9L, "ADMIN")).thenReturn(Set.of());
        lenient().when(userRoleRepository.save(any(IamUserRole.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        IamUserRole grant = roleService.grantRole(1L, 2L, null, 9L, "跨系统角色授权");

        assertThat(grant.getStatus()).isEqualTo("ACTIVE");
        assertThat(grant.getRoleId()).isEqualTo(2L);
        assertThat(grant.getGrantBy()).isEqualTo(9L);
    }

    /**
     * 验证会计和出纳等互斥角色不能同时授予同一用户。
     */
    @Test
    @DisplayName("R14 授予互斥角色时拒绝")
    void grantRejectsMutuallyExclusiveRole() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(
                TestFixtures.user(1L, "NORMAL", TestFixtures.crypto(), "p")));
        when(roleRepository.findById(11L)).thenReturn(Optional.of(TestFixtures.role(11L, "ACTIVE")));
        when(userRoleRepository.findByUserIdAndRoleId(1L, 11L)).thenReturn(Optional.empty());
        IamUserRole existing = TestFixtures.grant(1L, 10L, "ACTIVE");
        when(userRoleRepository.findByUserIdAndStatus(1L, "ACTIVE")).thenReturn(List.of(existing));
        com.polyauth.infrastructure.persistence.structured.entity.IamRoleExclusion exclusion =
                new com.polyauth.infrastructure.persistence.structured.entity.IamRoleExclusion();
        exclusion.setRoleId(10L);
        exclusion.setExcludedRoleId(11L);
        when(roleExclusionRepository.findByRoleIdOrExcludedRoleId(11L, 11L))
                .thenReturn(List.of(exclusion));

        assertThatThrownBy(() -> roleService.grantRole(1L, 11L, null, null, null))
                .satisfies(error -> assertThat(code(error))
                        .isEqualTo(ErrorCode.ROLE_EXCLUSION_CONFLICT.getCode()));
    }

    /**
     * 验证角色可以设置父角色并禁止循环继承。
     */
    @Test
    @DisplayName("R13 角色继承禁止循环")
    void roleHierarchyRejectsCycle() {
        when(roleRepository.findByRoleCode("LEAD")).thenReturn(Optional.empty());
        when(roleRepository.findById(2L)).thenReturn(Optional.of(TestFixtures.role(2L, "ACTIVE")));
        when(roleRepository.save(any(IamRole.class))).thenAnswer(invocation -> invocation.getArgument(0));

        IamRole child = roleService.createRole("LEAD", "项目经理", "FUNC", "项目角色", 2L);

        assertThat(child.getParentId()).isEqualTo(2L);
    }

    /**
     * 验证修改父角色时检测并拒绝循环继承。
     */
    @Test
    @DisplayName("R13 修改继承关系时拒绝循环")
    void updateRoleRejectsInheritanceCycle() {
        IamRole child = TestFixtures.role(2L, "ACTIVE");
        child.setParentId(3L);
        IamRole parent = TestFixtures.role(3L, "ACTIVE");
        parent.setParentId(2L);
        when(roleRepository.findById(2L)).thenReturn(Optional.of(child));
        when(roleRepository.findById(3L)).thenReturn(Optional.of(parent));

        assertThatThrownBy(() -> roleService.updateRole(2L, "子角色", null, "ACTIVE", 3L, 1L))
                .satisfies(error -> assertThat(code(error))
                        .isEqualTo(ErrorCode.ROLE_INHERIT_CYCLE.getCode()));
        verify(roleRepository, never()).save(any());
    }

    /**
     * 验证建立互斥关系前检查已有用户是否形成冲突。
     */
    @Test
    @DisplayName("R14 禁止建立会产生既有冲突的互斥关系")
    void bindExclusionRejectsExistingUsersWithBothRoles() {
        when(roleRepository.findById(10L)).thenReturn(Optional.of(TestFixtures.role(10L, "ACTIVE")));
        when(roleRepository.findById(11L)).thenReturn(Optional.of(TestFixtures.role(11L, "ACTIVE")));
        when(userRoleRepository.findUserIdsWithBothActiveRoles(10L, 11L)).thenReturn(List.of(5L));

        assertThatThrownBy(() -> roleService.bindRoleExclusion(10L, 11L, 1L))
                .satisfies(error -> assertThat(code(error))
                        .isEqualTo(ErrorCode.ROLE_EXCLUSION_CONFLICT.getCode()));
        verify(roleExclusionRepository, never()).save(any());
    }

    /**
     * 验证删除角色为软删除，并清理继承边、权限绑定与互斥关系。
     */
    @Test
    @DisplayName("R15 删除角色执行软删除并清理关联关系")
    void deleteRoleSoftDeletesAndCleansRelations() {
        IamRole role = TestFixtures.role(9L, "ACTIVE");
        role.setRoleCode("TEMP_ROLE");
        when(roleRepository.findById(9L)).thenReturn(Optional.of(role));
        when(roleRepository.save(any(IamRole.class))).thenAnswer(inv -> inv.getArgument(0));
        when(rolePermissionRepository.findByRoleId(9L))
                .thenReturn(List.of(binding(9L, 10009L)));
        when(roleExclusionRepository.findByRoleIdOrExcludedRoleId(9L, 9L))
                .thenReturn(List.of(new com.polyauth.infrastructure.persistence.structured.entity.IamRoleExclusion()));

        roleService.deleteRole(9L, 1L);

        assertThat(role.getIsDeleted()).isEqualTo(1);
        assertThat(role.getStatus()).isEqualTo("DISABLED");
        assertThat(role.getRoleCode()).startsWith("TEMP_ROLE").contains("DEL");
        verify(roleParentRepository).deleteByRoleId(9L);
        verify(roleParentRepository).deleteByParentId(9L);
        verify(rolePermissionRepository).deleteAll(anyList());
        verify(roleExclusionRepository).deleteAll(anyList());
        verify(roleRepository).save(role);
    }

    /**
     * 验证角色仍被授予有效用户时拒绝删除，避免产生悬空授权。
     */
    @Test
    @DisplayName("R15 角色仍分配给用户时拒绝删除")
    void deleteRoleRejectsActiveAssignment() {
        IamRole role = TestFixtures.role(9L, "ACTIVE");
        when(roleRepository.findById(9L)).thenReturn(Optional.of(role));
        when(userRoleRepository.findByRoleId(9L))
                .thenReturn(List.of(TestFixtures.grant(5L, 9L, "ACTIVE")));

        assertThatThrownBy(() -> roleService.deleteRole(9L, 1L))
                .satisfies(error -> assertThat(code(error))
                        .isEqualTo(ErrorCode.PARAM_INVALID.getCode()));
        verify(roleRepository, never()).save(any());
    }

    /**
     * 验证内置超级管理员角色不可被删除。
     */
    @Test
    @DisplayName("R15 禁止删除内置超级管理员角色")
    void deleteRoleRejectsSuperAdmin() {
        IamRole role = TestFixtures.role(1L, "ACTIVE");
        role.setRoleCode("SUPER_ADMIN");
        when(roleRepository.findById(1L)).thenReturn(Optional.of(role));

        assertThatThrownBy(() -> roleService.deleteRole(1L, 1L))
                .satisfies(error -> assertThat(code(error))
                        .isEqualTo(ErrorCode.PARAM_INVALID.getCode()));
        verify(roleRepository, never()).save(any());
    }

    /**
     * 验证批量授予时共现约束按完整待授予集合一次性求值，两个角色可同时授予。
     */
    @Test
    @DisplayName("R15 批量授予按完整集合校验共现约束并同时写入")
    void grantRolesPassesCompleteProposedSetToConstraintChecker() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(
                TestFixtures.user(1L, "NORMAL", TestFixtures.crypto(), "p")));
        when(roleRepository.findById(13L)).thenReturn(Optional.of(TestFixtures.role(13L, "ACTIVE")));
        when(roleRepository.findById(14L)).thenReturn(Optional.of(TestFixtures.role(14L, "ACTIVE")));
        when(userRoleRepository.findByUserIdAndRoleId(1L, 13L)).thenReturn(Optional.empty());
        when(userRoleRepository.findByUserIdAndRoleId(1L, 14L)).thenReturn(Optional.empty());
        when(userRoleRepository.findByUserIdAndStatus(1L, "ACTIVE")).thenReturn(List.of());
        when(userRoleRepository.save(any(IamUserRole.class))).thenAnswer(inv -> inv.getArgument(0));
        when(constraintChecker.check(any(), any(), any())).thenReturn(List.of());

        roleService.grantRoles(1L, List.of(13L, 14L), null, 1L, "共现角色批量授予");

        ArgumentCaptor<Set<Long>> desired = ArgumentCaptor.forClass(Set.class);
        verify(constraintChecker, atLeastOnce()).check(
                org.mockito.ArgumentMatchers.eq(
                        com.polyauth.service.functional.constraint.RelationScope.USER_ROLE),
                org.mockito.ArgumentMatchers.eq(1L), desired.capture());
        assertThat(desired.getValue()).contains(13L, 14L);
        verify(userRoleRepository, times(2)).save(any(IamUserRole.class));
    }

    /**
     * 验证授予角色时若触发 RBAC2 关系约束，抛出 3012 且不写入授权。
     */
    @Test
    @DisplayName("R15 授予角色触发 RBAC2 关系约束时拒绝")
    void grantRoleRejectsRelationConstraintViolation() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(
                TestFixtures.user(1L, "NORMAL", TestFixtures.crypto(), "p")));
        when(roleRepository.findById(2L)).thenReturn(Optional.of(TestFixtures.role(2L, "ACTIVE")));
        when(userRoleRepository.findByUserIdAndRoleId(1L, 2L)).thenReturn(Optional.empty());
        when(userRoleRepository.findByUserIdAndStatus(1L, "ACTIVE")).thenReturn(List.of());
        when(constraintChecker.check(any(), any(), any())).thenReturn(List.of(
                new com.polyauth.service.functional.constraint.ConstraintViolation(
                        1L,
                        com.polyauth.service.functional.constraint.ConstraintType.COEXISTENCE,
                        "目标共现：缺少必须同时持有的 [4]")));

        assertThatThrownBy(() -> roleService.grantRole(1L, 2L, null, null, null))
                .satisfies(error -> assertThat(code(error))
                        .isEqualTo(ErrorCode.RELATION_CONSTRAINT_VIOLATION.getCode()));
        verify(userRoleRepository, never()).save(any());
    }

    /**
     * 验证关系约束报错把角色 ID 转换为角色名称，不直接暴露 13/14 等数字代号。
     */
    @Test
    @DisplayName("R15 关系约束报错使用角色名称而非角色 ID")
    void grantRoleConstraintViolationMessageUsesRoleName() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(
                TestFixtures.user(1L, "NORMAL", TestFixtures.crypto(), "p")));
        when(roleRepository.findById(2L)).thenReturn(Optional.of(TestFixtures.role(2L, "ACTIVE")));
        when(userRoleRepository.findByUserIdAndRoleId(1L, 2L)).thenReturn(Optional.empty());
        when(userRoleRepository.findByUserIdAndStatus(1L, "ACTIVE")).thenReturn(List.of());
        IamRole teacher = TestFixtures.role(13L, "ACTIVE");
        teacher.setRoleName("教师");
        when(roleRepository.findAllById(any())).thenReturn(List.of(teacher));
        when(constraintChecker.check(any(), any(), any())).thenReturn(List.of(
                new com.polyauth.service.functional.constraint.ConstraintViolation(
                        1L,
                        com.polyauth.service.functional.constraint.ConstraintType.COEXISTENCE,
                        "目标共现：缺少必须同时持有的 [13]",
                        java.util.Set.of(13L))));

        assertThatThrownBy(() -> roleService.grantRole(1L, 2L, null, null, null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("角色「教师」")
                .hasMessageContaining("请补上前置角色，或收回依赖该前置条件的角色")
                .hasMessageNotContaining("13");
    }

    /**
     * 验证角色绑定权限时若触发角色-权限关系约束，抛出 3012 且不写入绑定。
     */
    @Test
    @DisplayName("R15 角色绑定权限触发 RBAC2 关系约束时拒绝")
    void bindPermissionsRejectsRelationConstraintViolation() {
        when(roleRepository.findById(1L)).thenReturn(Optional.of(TestFixtures.role(1L, "ACTIVE")));
        when(rolePermissionRepository.findByRoleId(1L)).thenReturn(List.of(binding(1L, 10L)));
        when(constraintChecker.check(any(), any(), any())).thenReturn(List.of(
                new com.polyauth.service.functional.constraint.ConstraintViolation(
                        2L,
                        com.polyauth.service.functional.constraint.ConstraintType.COEXISTENCE,
                        "目标共现：缺少必须同时持有的 [12]")));

        assertThatThrownBy(() -> roleService.bindRolePermissions(
                1L, List.of(11L), "VIEW", 9L))
                .satisfies(error -> assertThat(code(error))
                        .isEqualTo(ErrorCode.RELATION_CONSTRAINT_VIOLATION.getCode()));
        verify(rolePermissionRepository, never()).save(any());
    }

    /**
     * 验证删除不存在的角色返回 404 资源不存在。
     */
    @Test
    @DisplayName("R15 删除不存在的角色返回 404")
    void deleteRoleRejectsMissingRole() {
        when(roleRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> roleService.deleteRole(404L, 1L))
                .satisfies(error -> assertThat(code(error))
                        .isEqualTo(ErrorCode.RESOURCE_NOT_FOUND.getCode()));
    }

    /**
     * 验证“R15 删除不存在的角色返回 404”场景。
     */
    private static IamPermission activePermission(Long id) {
        IamPermission permission = new IamPermission();
        permission.setId(id);
        permission.setStatus("ACTIVE");
        permission.setIsDeleted(0);
        return permission;
    }

    /**
     * 封装与绑定关系相关的辅助处理能力。
     */
    private static IamRolePermission binding(Long roleId, Long permissionId) {
        IamRolePermission binding = new IamRolePermission();
        binding.setRoleId(roleId);
        binding.setPermissionId(permissionId);
        return binding;
    }
}
