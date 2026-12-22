package com.polyauth.infrastructure.persistence.constraint.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * RBAC2 关系约束实体（iam_relation_constraint）。
 *
 * <p>结构化与 DDD 两套后端共享该 JPA 实体与仓储，确保约束事实只有一份映射。
 */
@Data
@Entity
@Table(name = "iam_relation_constraint")
public class RelationConstraintEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "constraint_type", nullable = false, length = 16)
    private String constraintType;

    @Column(name = "relation_scope", nullable = false, length = 24)
    private String relationScope;

    @Column(name = "subject_id")
    private Long subjectId;

    @Column(name = "min_count")
    private Integer minCount;

    @Column(name = "max_count")
    private Integer maxCount;

    @Column(name = "enabled", nullable = false, columnDefinition = "tinyint")
    private Integer enabled;

    @Column(name = "description", length = 255)
    private String description;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
