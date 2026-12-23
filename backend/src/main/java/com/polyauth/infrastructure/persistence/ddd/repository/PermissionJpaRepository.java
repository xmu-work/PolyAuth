/* 文件说明：PermissionJpa持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.ddd.repository;

import com.polyauth.infrastructure.persistence.ddd.entity.PermissionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * 权限节点 Spring Data JPA Repository。
 */
public interface PermissionJpaRepository extends JpaRepository<PermissionEntity, Long> {

    /**
     * 查找符合条件的业务对象。
     */
    Optional<PermissionEntity> findBySystemIdAndPermissionCodeAndIsDeleted(
            Long systemId, String permissionCode, Integer isDeleted);

    /**
     * 查找符合条件的业务对象。
     */
    List<PermissionEntity> findBySystemIdAndIsDeletedOrderBySortNoAscIdAsc(
            Long systemId, Integer isDeleted);
}
