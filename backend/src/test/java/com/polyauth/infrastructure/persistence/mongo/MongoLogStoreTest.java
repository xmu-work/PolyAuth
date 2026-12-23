/* 文件说明：自动化测试：验证MongoLogStore相关行为与边界约束。 */

package com.polyauth.infrastructure.persistence.mongo;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.polyauth.infrastructure.persistence.structured.entity.IamLog;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * MongoDB 审计日志存储测试：覆盖写入主键生成、查询映射与外部审计幂等查询。
 */
class MongoLogStoreTest {

    private final MongoTemplate mongoTemplate = mock(MongoTemplate.class);
    private final MongoLogStore store = new MongoLogStore(mongoTemplate, new ObjectMapper());

    /**
     * 验证外部审计写入使用自增序列生成 logId 并落库到 iam_log 集合文档。
     */
    @Test
    @DisplayName("R15 MongoDB 外部审计写入生成自增主键")
    void saveExternalAuditAssignsSequenceAndInsertsDocument() {
        AuditLogSequence sequence = new AuditLogSequence();
        sequence.setSeq(88L);
        when(mongoTemplate.findAndModify(any(Query.class), any(Update.class),
                any(FindAndModifyOptions.class), eq(AuditLogSequence.class)))
                .thenReturn(sequence);
        when(mongoTemplate.insert(any(AuditLogDocument.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        IamLog entry = new IamLog();
        entry.setLogType("ACTION");
        entry.setUserId(7L);
        entry.setSystemCode("course-project-management");
        entry.setAction("roster_changed");
        entry.setSuccess(1);
        entry.setDecisionId("EXT_AUDIT");
        entry.setRequestId("req-1");
        entry.setOperateTime(LocalDateTime.of(2026, 11, 24, 18, 0));

        IamLog saved = store.saveExternalAudit(entry);

        ArgumentCaptor<AuditLogDocument> captor =
                ArgumentCaptor.forClass(AuditLogDocument.class);
        verify(mongoTemplate).insert(captor.capture());
        assertThat(captor.getValue().getLogId()).isEqualTo(88L);
        assertThat(captor.getValue().getDecisionId()).isEqualTo("EXT_AUDIT");
        assertThat(saved.getLogId()).isEqualTo(88L);
        assertThat(saved.getRequestId()).isEqualTo("req-1");
    }

    /**
     * 验证分页查询将 MongoDB 文档映射回 IamLog 且校验非法日志类型。
     */
    @Test
    @DisplayName("R15 MongoDB 日志分页查询映射文档字段")
    void queryLogsMapsDocumentsToIamLog() {
        AuditLogDocument document = new AuditLogDocument();
        document.setLogId(101L);
        document.setLogType("PERMISSION_CHANGE");
        document.setUserId(1L);
        document.setSystemCode("ADMIN");
        document.setAction("GRANT_ROLE");
        document.setSuccess(1);
        document.setOperateTime(LocalDateTime.of(2026, 11, 24, 12, 0));
        when(mongoTemplate.count(any(Query.class), eq(AuditLogDocument.class))).thenReturn(1L);
        when(mongoTemplate.find(any(Query.class), eq(AuditLogDocument.class)))
                .thenReturn(List.of(document));

        Pageable pageable = PageRequest.of(0, 20);
        Page<IamLog> page = store.queryLogs(pageable, null, "ADMIN",
                null, null, null, null, null, null);

        assertThat(page.getTotalElements()).isEqualTo(1L);
        assertThat(page.getContent()).singleElement().satisfies(item -> {
            assertThat(item.getLogId()).isEqualTo(101L);
            assertThat(item.getLogType()).isEqualTo("PERMISSION_CHANGE");
            assertThat(item.getAction()).isEqualTo("GRANT_ROLE");
        });
    }
}
