/* 文件说明：MongoAuditQueryRepositoryAdapter 属于基础设施实现，负责MongoAuditQueryRepository相关能力并隔离外部技术细节。 */

package com.polyauth.infrastructure.persistence.mongo;

import com.polyauth.infrastructure.persistence.structured.entity.IamLog;
import com.polyauth.service.ddd.domain.model.AuditEntry;
import com.polyauth.service.ddd.domain.model.AuditQuery;
import com.polyauth.service.ddd.domain.model.DomainPage;
import com.polyauth.service.ddd.domain.repository.AuditQueryRepository;
import com.polyauth.service.port.log.LogStore;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 审计查询端口的 MongoDB 适配器。
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnExpression(
        "'${app.backend-strategy:structured}' == 'ddd' and '${app.log-store:mongodb}' == 'mongodb'")
public class MongoAuditQueryRepositoryAdapter implements AuditQueryRepository {

    private final LogStore logStore;

    /**
     * 查找页面。
     */
    @Override
    public DomainPage<AuditEntry> findPage(AuditQuery query, int page, int pageSize) {
        Page<IamLog> result = logStore.queryLogs(
                PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.DESC, "operateTime")),
                query.userId(), query.systemCode(), query.logType(), query.username(),
                query.action(), query.success(), query.startTime(), query.endTime());
        return new DomainPage<>(result.getTotalElements(), page, pageSize,
                result.getContent().stream().map(this::toEntry).toList());
    }

    /**
     * 查找符合条件的业务对象。
     */
    @Override
    public List<AuditEntry> findForExport(AuditQuery query, int maxRows) {
        return logStore.exportLogs(query.userId(), query.systemCode(), query.logType(),
                        query.username(), query.action(), query.success(),
                        query.startTime(), query.endTime())
                .stream()
                .limit(maxRows)
                .map(this::toEntry)
                .toList();
    }

    /**
     * 转换为entry。
     */
    private AuditEntry toEntry(IamLog log) {
        return new AuditEntry(log.getLogId(), log.getLogType(), log.getUserId(),
                log.getUsername(), log.getAction(), log.getOperateTime(), log.getSuccess(),
                log.getTarget(), log.getIp(), log.getSystemCode(), log.getDetail(),
                log.getBeforeSnapshot(), log.getAfterSnapshot(), log.getDecisionId(),
                log.getRequestId());
    }
}
