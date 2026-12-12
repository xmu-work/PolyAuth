package com.polyauth.infrastructure.persistence.mongo;

import com.polyauth.service.ddd.application.port.AuditTrail;
import com.polyauth.service.port.log.LogStore;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Repository;

/**
 * 统一审计端口的 MongoDB 适配器。
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnExpression(
        "'${app.backend-strategy:structured}' == 'ddd' and '${app.log-store:mongodb}' == 'mongodb'")
public class MongoAuditTrailAdapter implements AuditTrail {

    private final LogStore logStore;

    @Override
    public void recordLogin(Long userId, String userNo, String systemCode, boolean success,
                            String error, String clientIp, String requestId) {
        logStore.record(userId, userNo, systemCode, "LOGIN", userNo, null,
                clientIp, success, error, requestId);
    }

    @Override
    public void recordRequest(Long userId, String userNo, String systemCode, String action,
                              String target, String clientIp, boolean success,
                              String error, String requestId) {
        logStore.record(userId, userNo, systemCode, action, target, null,
                clientIp, success, error, requestId);
    }

    @Override
    public void recordPermissionChange(Long operatorId, String systemCode, String action,
                                       String target, Object before, Object after) {
        logStore.recordPermissionChange(operatorId, systemCode, action, target,
                before, after, null, null);
    }
}
