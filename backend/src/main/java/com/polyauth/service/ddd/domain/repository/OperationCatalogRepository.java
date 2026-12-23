/* 文件说明：声明 OperationCatalogRepository 领域仓储端口，为业务层提供领域对象存取能力。 */

package com.polyauth.service.ddd.domain.repository;

import java.util.Optional;

/**
 * 已登记 API 操作目录只读端口。
 */
public interface OperationCatalogRepository {

    /**
     * 查找符合条件的业务对象。
     */
    Optional<ApiPermissionLookup> findByRequest(
            String apiPath, String httpMethod);

    /**
     * 查找符合条件的业务对象。
     */
    Optional<ApiPermissionLookup> findByOperation(
            String systemCode, String operationId);
}
