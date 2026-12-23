/* 文件说明：JpaApiAdministrationRepositoryAdapter 将业务端口适配到对应实现，并完成边界数据转换。 */

package com.polyauth.infrastructure.persistence.ddd.adapter;

import com.polyauth.service.ddd.domain.model.ApiEndpoint;
import com.polyauth.service.ddd.domain.repository.ApiAdministrationRepository;
import com.polyauth.infrastructure.persistence.ddd.mapper.CatalogMapper;
import com.polyauth.infrastructure.persistence.ddd.repository.ApiJpaRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * API 管理仓储端口的 JPA 适配器。
 */
@Repository
@ConditionalOnProperty(name = "app.backend-strategy", havingValue = "ddd")
public class JpaApiAdministrationRepositoryAdapter
        implements ApiAdministrationRepository {

    private final ApiJpaRepository repository;

    /**
     * 注入 API JPA Repository。
     */
    public JpaApiAdministrationRepositoryAdapter(ApiJpaRepository repository) {
        this.repository = repository;
    }

    /**
     * 查找符合条件的业务对象。
     */
    @Override
    public Optional<ApiEndpoint> findById(Long apiId) {
        return repository.findById(apiId).map(CatalogMapper::toDomain);
    }

    /**
     * 查找符合条件的业务对象。
     */
    @Override
    public Optional<ApiEndpoint> findBySystemAndCode(Long systemId, String code) {
        return repository.findBySystemIdAndApiCodeAndIsDeleted(systemId, code, 0)
                .map(CatalogMapper::toDomain);
    }

    /**
     * 查找符合条件的业务对象。
     */
    @Override
    public Optional<ApiEndpoint> findByPathAndMethod(String path, String method) {
        return repository.findByApiPathAndHttpMethodAndIsDeleted(path, method, 0)
                .map(CatalogMapper::toDomain);
    }

    /**
     * 查找符合条件的业务对象。
     */
    @Override
    public List<ApiEndpoint> findBySystem(Long systemId) {
        return repository.findBySystemIdAndIsDeletedOrderByIdAsc(systemId, 0)
                .stream().map(CatalogMapper::toDomain).toList();
    }

    /**
     * 查找符合条件的业务对象。
     */
    @Override
    public List<ApiEndpoint> findByPermission(Long permissionId) {
        return repository.findByPermissionIdAndIsDeletedOrderByIdAsc(permissionId, 0)
                .stream().map(CatalogMapper::toDomain).toList();
    }

    /**
     * 保存目标数据并返回持久化结果。
     */
    @Override
    public ApiEndpoint save(ApiEndpoint api) {
        return CatalogMapper.toDomain(
                repository.save(CatalogMapper.toEntity(api)));
    }
}
