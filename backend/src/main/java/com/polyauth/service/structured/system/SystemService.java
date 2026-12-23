/* 文件说明：系统业务服务，实现对应模块的结构化业务规则与事务编排。 */

package com.polyauth.service.structured.system;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import com.polyauth.service.port.system.SystemUseCase;

import com.polyauth.service.common.enums.ErrorCode;
import com.polyauth.service.common.exception.BusinessException;
import com.polyauth.infrastructure.persistence.structured.entity.IamSystem;
import com.polyauth.infrastructure.persistence.structured.repository.IamSystemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 多系统登记能力。只管理接入系统本身，不承载权限或 API。
 */
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.backend-strategy", havingValue = "structured", matchIfMissing = true)
public class SystemService implements SystemUseCase {

    private static final String STATUS_ACTIVE = IamSystem.STATUS_ACTIVE;

    private final IamSystemRepository systemRepository;

    /**
     * 注册系统。
     */
    @Transactional
    public IamSystem registerSystem(String systemCode, String systemName, String description) {
        if (systemRepository.findBySystemCode(systemCode).isPresent()) {
            throw new BusinessException(ErrorCode.RESOURCE_DUPLICATE, "系统编码已存在: " + systemCode);
        }
        LocalDateTime now = LocalDateTime.now();
        IamSystem system = new IamSystem();
        system.setSystemCode(systemCode);
        system.setSystemName(systemName);
        system.setDescription(description);
        system.setStatus(STATUS_ACTIVE);
        system.setIsDeleted(0);
        system.setCreatedAt(now);
        system.setUpdatedAt(now);
        return systemRepository.save(system);
    }

    /**
     * 查询系统。
     */
    public List<IamSystem> listSystems() {
        return systemRepository.findAll().stream().filter(s -> s.getIsDeleted() == 0).toList();
    }

    /**
     * 获取系统。
     */
    public IamSystem getSystem(Long systemId) {
        return systemRepository.findById(systemId)
                .filter(s -> s.getIsDeleted() == 0)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND, "系统不存在: " + systemId));
    }
}
