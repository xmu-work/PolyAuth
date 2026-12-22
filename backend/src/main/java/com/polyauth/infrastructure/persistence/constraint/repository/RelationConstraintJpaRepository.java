package com.polyauth.infrastructure.persistence.constraint.repository;

import com.polyauth.infrastructure.persistence.constraint.entity.RelationConstraintEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * RBAC2 关系约束主表 JPA 仓储。
 */
public interface RelationConstraintJpaRepository
        extends JpaRepository<RelationConstraintEntity, Long> {

    /**
     * 按关系域查询约束，按主键升序保持稳定展示顺序。
     */
    List<RelationConstraintEntity> findByRelationScopeOrderByIdAsc(String relationScope);

    /**
     * 读取历史角色互斥表，供约束核验前转换为二元互斥事实。
     *
     * <p>使用 Spring Data JPA 原生查询以兼容未升级到新约束表的历史库结构。
     */
    @Query(value = "SELECT id, role_id, excluded_role_id FROM iam_role_exclusion ORDER BY id",
            nativeQuery = true)
    List<Object[]> findLegacyRoleExclusions();
}
