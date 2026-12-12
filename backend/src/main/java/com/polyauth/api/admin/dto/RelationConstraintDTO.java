package com.polyauth.api.admin.dto;

import com.polyauth.service.functional.constraint.ConstraintType;
import com.polyauth.service.functional.constraint.RelationScope;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * RBAC2 关系约束创建请求。
 */
@Data
public class RelationConstraintDTO {

    @NotNull
    private ConstraintType constraintType;

    @NotNull
    private RelationScope relationScope;

    @Positive
    private Long subjectId;

    @Size(max = 200)
    private List<@Positive Long> itemIds;

    private Integer minCount;

    private Integer maxCount;

    @Size(max = 255)
    private String description;
}
