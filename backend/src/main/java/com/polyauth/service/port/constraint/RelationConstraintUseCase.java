/* 文件说明：RelationConstraintUseCase 负责RelationConstraint相关职责。 */

package com.polyauth.service.port.constraint;

import com.polyauth.service.functional.constraint.ConstraintType;
import com.polyauth.service.functional.constraint.RelationScope;

import java.util.List;

/**
 * RBAC2 关系约束管理端口。
 *
 * <p>结构化实现与 DDD 实现共享同一外部契约；约束检查逻辑位于函数式核心。
 */
public interface RelationConstraintUseCase {

    /**
     * 查询约束；scope 为空时返回全部。
     */
    List<RelationConstraintData> list(RelationScope scope);

    /**
     * 新建约束。
     */
    RelationConstraintData create(ConstraintType type, RelationScope scope, Long subjectId,
                                  List<Long> itemIds, Integer minCount, Integer maxCount,
                                  String description, Long operatorId);

    /**
     * 删除约束。
     */
    void delete(Long constraintId, Long operatorId);
}
