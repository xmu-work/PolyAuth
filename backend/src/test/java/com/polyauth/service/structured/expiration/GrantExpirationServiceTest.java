/* 文件说明：自动化测试：验证GrantExpirationService相关行为与边界约束。 */

package com.polyauth.service.structured.expiration;

import com.polyauth.service.structured.log.LogService;
import com.polyauth.infrastructure.persistence.structured.entity.IamUserRole;
import com.polyauth.infrastructure.persistence.structured.repository.IamUserRoleRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

/**
 * 临时授权到期回收测试。
 */
@ExtendWith(MockitoExtension.class)
class GrantExpirationServiceTest {

    @Mock
    private IamUserRoleRepository userRoleRepository;
    @Mock
    private LogService logService;
    @InjectMocks
    private GrantExpirationService service;

    /**
     * 验证用户角色到期后写回 EXPIRED 并保存审计快照。
     */
    @Test
    @DisplayName("R25 临时授权到期自动回收")
    void expiresUserRole() {
        IamUserRole userRole = new IamUserRole();
        userRole.setUserId(1L);
        userRole.setRoleId(2L);
        userRole.setStatus("ACTIVE");
        when(userRoleRepository.findByStatusAndExpireTimeBefore(
                any(String.class), any(LocalDateTime.class))).thenReturn(List.of(userRole));

        ExpirationResult result = service.expireDueGrants();

        assertThat(result).isEqualTo(new ExpirationResult(1));
        assertThat(userRole.getStatus()).isEqualTo("EXPIRED");
        verify(userRoleRepository).saveAll(List.of(userRole));
        verify(logService).recordPermissionChange(
                any(), any(String.class), any(String.class), any(String.class),
                any(), any(), any(), any());
    }
}
