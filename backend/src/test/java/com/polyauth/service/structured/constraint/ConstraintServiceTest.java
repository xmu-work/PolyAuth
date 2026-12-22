package com.polyauth.service.structured.constraint;

import com.polyauth.infrastructure.persistence.constraint.RelationConstraintStore;
import com.polyauth.infrastructure.persistence.structured.entity.IamRole;
import com.polyauth.infrastructure.persistence.structured.entity.IamUser;
import com.polyauth.infrastructure.persistence.structured.entity.IamUserRole;
import com.polyauth.infrastructure.persistence.structured.repository.IamPermissionRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamRolePermissionRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamRoleRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamUserRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamUserRoleRepository;
import com.polyauth.service.common.exception.BusinessException;
import com.polyauth.service.functional.constraint.CoexistenceConstraintRule;
import com.polyauth.service.functional.constraint.ConstraintEngine;
import com.polyauth.service.functional.constraint.ConstraintType;
import com.polyauth.service.functional.constraint.MutualExclusionConstraintRule;
import com.polyauth.service.functional.constraint.RelationScope;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConstraintServiceTest {

    @Mock
    private RelationConstraintStore constraintStore;
    @Mock
    private IamUserRoleRepository userRoleRepository;
    @Mock
    private IamUserRepository userRepository;
    @Mock
    private IamRoleRepository roleRepository;
    @Mock
    private IamRolePermissionRepository rolePermissionRepository;
    @Mock
    private IamPermissionRepository permissionRepository;

    private ConstraintService service;

    @BeforeEach
    void setUp() {
        service = new ConstraintService(constraintStore,
                new ConstraintEngine(List.of(
                        new MutualExclusionConstraintRule(),
                        new CoexistenceConstraintRule())),
                userRoleRepository, userRepository, roleRepository,
                rolePermissionRepository, permissionRepository);
        IamUser user = new IamUser();
        user.setId(1L);
        user.setUserNo("SG000002");
        lenient().when(userRepository.findById(1L)).thenReturn(Optional.of(user));
    }

    /**
     * 验证新增互斥约束时，若已有用户同时持有冲突角色，则拒绝并提示去掉一个冲突角色。
     */
    @Test
    @DisplayName("新增互斥约束拒绝已有冲突用户并给出处理建议")
    void createMutexRejectsExistingUserHoldingBothRoles() {
        when(roleRepository.findAllById(anyCollection()))
                .thenReturn(List.of(role(101L, "教师"), role(102L, "学生")));
        when(userRoleRepository.findByRoleId(101L)).thenReturn(List.of(grant(1L, 101L)));
        when(userRoleRepository.findByRoleId(102L)).thenReturn(List.of(grant(1L, 102L)));

        assertThatThrownBy(() -> service.create(ConstraintType.MUTEX, RelationScope.USER_ROLE,
                null, List.of(101L, 102L), null, null, "教师与学生互斥", 1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("用户「SG000002」")
                .hasMessageContaining("角色「教师」", "角色「学生」")
                .hasMessageContaining("请先去掉其中一个冲突角色")
                .hasMessageNotContaining("101")
                .hasMessageNotContaining("102");
        verify(constraintStore, never()).create(any(), anyLong());
    }

    /**
     * 验证新增共现约束时，若已有用户缺少前置角色，则拒绝并给出补全或收回建议。
     */
    @Test
    @DisplayName("新增共现约束拒绝已有违规用户并给出处理建议")
    void createCoexistenceRejectsExistingUserMissingPrerequisite() {
        when(roleRepository.findAllById(anyCollection()))
                .thenReturn(List.of(role(101L, "教师"), role(102L, "学生")));
        when(userRoleRepository.findByRoleId(101L)).thenReturn(List.of(grant(1L, 101L)));
        when(userRoleRepository.findByRoleId(102L)).thenReturn(List.of());

        assertThatThrownBy(() -> service.create(ConstraintType.COEXISTENCE, RelationScope.USER_ROLE,
                null, List.of(101L, 102L), null, null, "教师与学生共现", 1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("角色「教师」", "角色「学生」")
                .hasMessageContaining("请先补上前置角色，或收回依赖该前置条件的角色")
                .hasMessageNotContaining("101")
                .hasMessageNotContaining("102");
        verify(constraintStore, never()).create(any(), anyLong());
    }

    /**
     * 验证没有存量违规时允许创建新约束。
     */
    @Test
    @DisplayName("存量用户满足约束时允许创建")
    void createAllowsWhenNoExistingViolation() {
        when(userRoleRepository.findByRoleId(101L)).thenReturn(List.of());
        when(userRoleRepository.findByRoleId(102L)).thenReturn(List.of());
        when(constraintStore.create(any(), anyLong()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.create(ConstraintType.COEXISTENCE, RelationScope.USER_ROLE,
                null, List.of(101L, 102L), null, null, "教师与学生共现", 1L);

        verify(constraintStore).create(any(), anyLong());
    }

    private IamRole role(Long id, String name) {
        IamRole role = new IamRole();
        role.setId(id);
        role.setRoleName(name);
        return role;
    }

    private IamUserRole grant(Long userId, Long roleId) {
        IamUserRole grant = new IamUserRole();
        grant.setUserId(userId);
        grant.setRoleId(roleId);
        grant.setStatus("ACTIVE");
        return grant;
    }
}
