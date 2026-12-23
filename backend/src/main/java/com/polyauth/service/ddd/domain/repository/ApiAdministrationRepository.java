/* 文件说明：声明 ApiAdministrationRepository 领域仓储端口，为业务层提供领域对象存取能力。 */

package com.polyauth.service.ddd.domain.repository;

import com.polyauth.service.ddd.domain.model.ApiEndpoint;

import java.util.List;
import java.util.Optional;

/**
 * 后端 API 管理仓储端口。
 */
public interface ApiAdministrationRepository {

    /**
     * 查找符合条件的业务对象。
     */
    Optional<ApiEndpoint> findById(Long apiId);

    /**
     * 查找符合条件的业务对象。
     */
    Optional<ApiEndpoint> findBySystemAndCode(Long systemId, String code);

    /**
     * 查找符合条件的业务对象。
     */
    Optional<ApiEndpoint> findByPathAndMethod(String path, String method);

    /**
     * 查找符合条件的业务对象。
     */
    List<ApiEndpoint> findBySystem(Long systemId);

    /**
     * 查找符合条件的业务对象。
     */
    List<ApiEndpoint> findByPermission(Long permissionId);

    /**
     * 保存目标数据并返回持久化结果。
     */
    ApiEndpoint save(ApiEndpoint api);
}
