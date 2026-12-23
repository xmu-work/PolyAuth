/* 文件说明：AuditLogJpa持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.ddd.repository;

import com.polyauth.infrastructure.persistence.ddd.entity.AuditLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

/**
 * 只追加审计日志 Spring Data JPA Repository。
 */
public interface AuditLogJpaRepository extends JpaRepository<AuditLogEntity, Long>,
        JpaSpecificationExecutor<AuditLogEntity> {

    /**
     * 查找符合条件的业务对象。
     */
    Optional<AuditLogEntity> findFirstBySystemCodeAndDecisionIdAndRequestId(
            String systemCode, String decisionId, String requestId);
}
