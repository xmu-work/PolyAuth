package com.polyauth.infrastructure.persistence.constraint.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

/**
 * RBAC2 关系约束成员实体（iam_relation_constraint_item）。
 */
@Data
@Entity
@Table(name = "iam_relation_constraint_item")
public class RelationConstraintItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "constraint_id", nullable = false)
    private Long constraintId;

    @Column(name = "item_id", nullable = false)
    private Long itemId;

    @Column(name = "item_order", nullable = false)
    private Integer itemOrder;
}
