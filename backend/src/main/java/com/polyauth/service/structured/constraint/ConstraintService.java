package com.polyauth.service.structured.constraint;

import com.polyauth.service.common.enums.ErrorCode;
import com.polyauth.service.common.exception.BusinessException;
import com.polyauth.service.functional.constraint.ConstraintDefinitionValidator;
import com.polyauth.service.functional.constraint.ConstraintFact;
import com.polyauth.service.functional.constraint.ConstraintType;
import com.polyauth.service.functional.constraint.RelationScope;
import com.polyauth.service.port.constraint.RelationConstraintData;
import com.polyauth.service.port.constraint.RelationConstraintUseCase;
import com.polyauth.infrastructure.persistence.constraint.RelationConstraintStore;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 结构化后端的 RBAC2 关系约束管理服务。
 *
 * <p>采用事务脚本风格：参数校验、落库、异常翻译集中在过程内；
 * 约束语义本身由函数式核心承担。
 */
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.backend-strategy", havingValue = "structured", matchIfMissing = true)
public class ConstraintService implements RelationConstraintUseCase {

    private final RelationConstraintStore constraintStore;

    @Override
    public List<RelationConstraintData> list(RelationScope scope) {
        List<ConstraintFact> facts = scope == null
                ? constraintStore.findAll()
                : constraintStore.findAll().stream()
                        .filter(fact -> fact.scope() == scope)
                        .toList();
        return facts.stream().map(RelationConstraintData::from).toList();
    }

    @Override
    @Transactional
    public RelationConstraintData create(ConstraintType type, RelationScope scope,
                                         Long subjectId, List<Long> itemIds,
                                         Integer minCount, Integer maxCount,
                                         String description, Long operatorId) {
        String invalid = ConstraintDefinitionValidator.validate(
                type, scope, itemIds, minCount, maxCount);
        if (invalid != null) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, invalid);
        }
        ConstraintFact saved = constraintStore.create(new ConstraintFact(
                null, type, scope, subjectId,
                itemIds == null ? List.of() : itemIds,
                minCount, maxCount, true, description), operatorId);
        return RelationConstraintData.from(saved);
    }

    @Override
    @Transactional
    public void delete(Long constraintId, Long operatorId) {
        if (constraintId == null || constraintId <= 0) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "约束 ID 非法");
        }
        constraintStore.delete(constraintId);
    }
}
