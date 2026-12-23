/* 文件说明：IamLog持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.structured.repository;

import com.polyauth.infrastructure.persistence.structured.entity.IamLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 统一审计日志表 {@code iam_log} 的 Spring Data JPA 仓储。
 *
 * <p>支持登录、接口访问和权限变更日志的持久化、分页条件查询、导出及外部审计幂等查询。
 * 该仓储只负责日志数据访问，具体审计内容由日志服务组装。
 */
@Repository
public interface IamLogRepository extends JpaRepository<IamLog, Long>, JpaSpecificationExecutor<IamLog> {
    /**
     * 执行 findByOperateTimeBetween 对应的辅助处理，并保持所在模块的状态一致。
     */
    List<IamLog> findByOperateTimeBetween(LocalDateTime start, LocalDateTime end);
    /**
     * 查找符合条件的业务对象。
     */
    List<IamLog> findByUserId(Long userId);
    /**
     * 查找符合条件的业务对象。
     */
    Page<IamLog> findByUserId(Long userId, Pageable pageable);
    /**
     * 查找符合条件的业务对象。
     */
    Optional<IamLog> findFirstBySystemCodeAndDecisionIdAndRequestId(
            String systemCode, String decisionId, String requestId);
}
