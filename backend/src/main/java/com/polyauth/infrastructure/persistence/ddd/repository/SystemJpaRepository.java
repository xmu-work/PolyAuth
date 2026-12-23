/* 文件说明：SystemJpa持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.ddd.repository;

import com.polyauth.infrastructure.persistence.ddd.entity.SystemEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * 业务系统 Spring Data JPA Repository。
 */
public interface SystemJpaRepository extends JpaRepository<SystemEntity, Long> {

    /**
     * 查找符合条件的业务对象。
     */
    Optional<SystemEntity> findBySystemCodeAndIsDeleted(String systemCode, Integer isDeleted);

    /**
     * 查找符合条件的业务对象。
     */
    List<SystemEntity> findByIsDeleted(Integer isDeleted);
}
