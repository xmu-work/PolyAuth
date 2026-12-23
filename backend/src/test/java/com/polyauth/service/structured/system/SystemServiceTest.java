/* 文件说明：自动化测试：验证SystemService相关行为与边界约束。 */

package com.polyauth.service.structured.system;

import com.polyauth.service.common.enums.ErrorCode;
import com.polyauth.service.common.exception.BusinessException;
import com.polyauth.infrastructure.persistence.structured.entity.IamSystem;
import com.polyauth.infrastructure.persistence.structured.repository.IamSystemRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SystemServiceTest {

    @Mock
    private IamSystemRepository systemRepository;
    @InjectMocks
    private SystemService systemService;

    /**
     * 验证“registerAndListActiveSystems”所描述的业务场景。
     */
    @Test
    void registerAndListActiveSystems() {
        when(systemRepository.findBySystemCode("OA")).thenReturn(Optional.empty());
        when(systemRepository.save(any(IamSystem.class))).thenAnswer(inv -> inv.getArgument(0));

        IamSystem created = systemService.registerSystem("OA", "协同办公", null);

        assertThat(created.getStatus()).isEqualTo("ACTIVE");
        assertThat(created.getIsDeleted()).isZero();
    }

    /**
     * 验证“duplicateSystemCodeIsRejected”所描述的业务场景。
     */
    @Test
    void duplicateSystemCodeIsRejected() {
        when(systemRepository.findBySystemCode("OA")).thenReturn(Optional.of(new IamSystem()));

        assertThatThrownBy(() -> systemService.registerSystem("OA", "协同办公", null))
                .satisfies(e -> assertThat(((BusinessException) e).getCode())
                        .isEqualTo(ErrorCode.RESOURCE_DUPLICATE.getCode()));
        verify(systemRepository, never()).save(any());
    }

    /**
     * 验证“listFiltersDeletedSystems”所描述的业务场景。
     */
    @Test
    void listFiltersDeletedSystems() {
        IamSystem active = new IamSystem();
        active.setIsDeleted(0);
        IamSystem deleted = new IamSystem();
        deleted.setIsDeleted(1);
        when(systemRepository.findAll()).thenReturn(List.of(active, deleted));

        assertThat(systemService.listSystems()).containsExactly(active);
    }
}
