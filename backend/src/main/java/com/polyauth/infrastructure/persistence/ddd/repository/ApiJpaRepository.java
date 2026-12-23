/* 文件说明：ApiJpa持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.ddd.repository;

import com.polyauth.infrastructure.persistence.ddd.entity.ApiEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * 后端 API 目录 Spring Data JPA Repository。
 */
public interface ApiJpaRepository extends JpaRepository<ApiEntity, Long> {

    /**
     * 查找符合条件的业务对象。
     */
    Optional<ApiEntity> findBySystemIdAndApiCodeAndIsDeleted(
            Long systemId, String apiCode, Integer isDeleted);

    /**
     * 查找符合条件的业务对象。
     */
    Optional<ApiEntity> findBySystemIdAndApiPathAndHttpMethodAndIsDeleted(
            Long systemId, String apiPath, String httpMethod, Integer isDeleted);

    /**
     * 查找符合条件的业务对象。
     */
    Optional<ApiEntity> findByApiPathAndHttpMethodAndIsDeleted(
            String apiPath, String httpMethod, Integer isDeleted);

    /**
     * 查找符合条件的业务对象。
     */
    List<ApiEntity> findBySystemIdAndIsDeletedOrderByIdAsc(
            Long systemId, Integer isDeleted);

    /**
     * 查找符合条件的业务对象。
     */
    List<ApiEntity> findByPermissionIdAndIsDeletedOrderByIdAsc(
            Long permissionId, Integer isDeleted);
}
