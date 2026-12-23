/* 文件说明：声明 AuditQueryRepository 领域仓储端口，为业务层提供领域对象存取能力。 */

package com.polyauth.service.ddd.domain.repository;

import com.polyauth.service.ddd.domain.model.AuditEntry;
import com.polyauth.service.ddd.domain.model.AuditQuery;
import com.polyauth.service.ddd.domain.model.DomainPage;

import java.util.List;

/**
 * 审计日志查询仓储端口。
 */
public interface AuditQueryRepository {

    /**
     * 查找页面。
     */
    DomainPage<AuditEntry> findPage(AuditQuery query, int page, int pageSize);

    /**
     * 查找符合条件的业务对象。
     */
    List<AuditEntry> findForExport(AuditQuery query, int maxRows);
}
