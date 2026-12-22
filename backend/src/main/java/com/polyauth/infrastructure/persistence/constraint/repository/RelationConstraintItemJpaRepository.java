package com.polyauth.infrastructure.persistence.constraint.repository;

import com.polyauth.infrastructure.persistence.constraint.entity.RelationConstraintItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * RBAC2 关系约束成员表 JPA 仓储。
 */
public interface RelationConstraintItemJpaRepository
        extends JpaRepository<RelationConstraintItemEntity, Long> {

    /**
     * 按约束与成员顺序读取约束项。
     */
    List<RelationConstraintItemEntity> findByConstraintIdOrderByItemOrderAscIdAsc(
            Long constraintId);

    /**
     * 删除某条约束下的全部成员。
     */
    void deleteByConstraintId(Long constraintId);
}
