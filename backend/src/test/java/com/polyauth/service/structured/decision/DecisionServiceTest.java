/* 文件说明：自动化测试：验证DecisionService相关行为与边界约束。 */

package com.polyauth.service.structured.decision;

import com.polyauth.TestFixtures;
import com.polyauth.infrastructure.crypto.CryptoComponent;
import com.polyauth.infrastructure.persistence.structured.entity.IamRole;
import com.polyauth.infrastructure.persistence.structured.entity.IamUser;
import com.polyauth.infrastructure.persistence.structured.entity.IamUserRole;
import com.polyauth.infrastructure.persistence.structured.repository.IamPermissionRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamRolePermissionRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamRoleParentRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamRoleRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamUserRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamUserRoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DecisionServiceTest {

    @Mock
    private IamUserRepository userRepository;
    @Mock
    private IamUserRoleRepository userRoleRepository;
    @Mock
    private IamRoleRepository roleRepository;
    @Mock
    private IamRoleParentRepository roleParentRepository;
    @Mock
    private IamRolePermissionRepository rolePermissionRepository;
    @Mock
    private IamPermissionRepository permissionRepository;
    @InjectMocks
    private DecisionService decisionService;

    private final CryptoComponent crypto = TestFixtures.crypto();
    private IamUserRole grant;
    private IamRole role;
    private IamUser user;

    /**
     * 初始化每个测试所需的公共对象、夹具和依赖。
     */
    @BeforeEach
    void setUp() {
        user = TestFixtures.user(1L, "NORMAL", crypto, "p");
        grant = TestFixtures.grant(1L, 2L, "ACTIVE");
        role = TestFixtures.role(2L, "ACTIVE");

        lenient().when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        lenient().when(userRoleRepository.findByUserIdAndStatus(1L, "ACTIVE")).thenReturn(List.of(grant));
        lenient().when(roleRepository.findAllById(any())).thenReturn(List.of(role));
        lenient().when(roleParentRepository.findByRoleIdIn(any())).thenReturn(List.of());
        lenient().when(rolePermissionRepository.findGrantedPermissions(any(), eq("ADMIN")))
                .thenReturn(List.of(granted(100L, "ALL", "ALL")));
        lenient().when(rolePermissionRepository.findGrantedPermissions(any(), eq("OA")))
                .thenReturn(List.of(granted(200L, "ALL", "ALL")));
    }

    /**
     * 构造带权限标识及允许、必需操作值的授权视图。
     */
    private static IamRolePermissionRepository.GrantedPermissionView granted(
            Long permissionId, String allowed, String required) {
        return new IamRolePermissionRepository.GrantedPermissionView() {
            /**
             * 获取权限标识。
             */
            @Override
            public Long getPermissionId() {
                return permissionId;
            }

            /**
             * 获取允许操作。
             */
            @Override
            public String getAllowedAction() {
                return allowed;
            }

            /**
             * 获取校验操作。
             */
            @Override
            public String getRequiredAction() {
                return required;
            }
        };
    }

    /**
     * 验证“returnsOnlyPermissionsOfRequestedSystem”所描述的业务场景。
     */
    @Test
    void returnsOnlyPermissionsOfRequestedSystem() {
        assertThat(decisionService.getUserPermissions(1L, "ADMIN")).containsExactly(100L);
        assertThat(decisionService.hasPermission(1L, "ADMIN", 100L)).isTrue();
        assertThat(decisionService.hasPermission(1L, "ADMIN", 200L)).isFalse();
        assertThat(decisionService.getUserPermissions(1L, "OA")).containsExactly(200L);
    }

    /**
     * 验证“abnormalOrMissingUserHasNoPermissions”所描述的业务场景。
     */
    @Test
    void abnormalOrMissingUserHasNoPermissions() {
        user.setAccountStatus("DISABLED");
        when(userRepository.findById(9L)).thenReturn(Optional.empty());

        assertThat(decisionService.getUserPermissions(1L, "ADMIN")).isEmpty();
        assertThat(decisionService.getUserPermissions(9L, "ADMIN")).isEmpty();
    }

    /**
     * 验证“expiredGrantIsIgnored”所描述的业务场景。
     */
    @Test
    void expiredGrantIsIgnored() {
        grant.setExpireTime(LocalDateTime.now().minusMinutes(1));
        assertThat(decisionService.getUserPermissions(1L, "ADMIN")).isEmpty();
    }

    /**
     * 验证“disabledRoleGrantsNothing”所描述的业务场景。
     */
    @Test
    void disabledRoleGrantsNothing() {
        role.setStatus("DISABLED");
        assertThat(decisionService.getUserPermissions(1L, "ADMIN")).isEmpty();
    }

    /**
     * 验证“dataViewExpandsToAllViewPermissions”所描述的业务场景。
     */
    @Test
    void dataViewExpandsToAllViewPermissions() {
        when(rolePermissionRepository.findGrantedPermissions(any(), eq("ADMIN")))
                .thenReturn(List.of(granted(10009L, "VIEW", "VIEW")));
        when(permissionRepository.findViewPermissionIds("ADMIN"))
                .thenReturn(Set.of(10001L, 20001L));

        assertThat(decisionService.getUserPermissions(1L, "ADMIN"))
                .containsExactlyInAnyOrder(10009L, 10001L, 20001L);
    }

    /**
     * 验证“allowedActionMustCoverRequiredAction”所描述的业务场景。
     */
    @Test
    void allowedActionMustCoverRequiredAction() {
        when(rolePermissionRepository.findGrantedPermissions(any(), eq("ADMIN")))
                .thenReturn(List.of(granted(100L, "VIEW", "VIEW_EDIT")));
        assertThat(decisionService.getUserPermissions(1L, "ADMIN")).isEmpty();
    }

}
