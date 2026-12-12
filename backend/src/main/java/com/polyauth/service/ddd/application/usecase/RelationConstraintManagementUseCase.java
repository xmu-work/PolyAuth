package com.polyauth.service.ddd.application.usecase;

import com.polyauth.service.ddd.application.exception.ApplicationErrorCode;
import com.polyauth.service.ddd.application.exception.UseCaseException;
import com.polyauth.service.ddd.application.port.RelationConstraintPort;
import com.polyauth.service.functional.constraint.ConstraintDefinitionValidator;
import com.polyauth.service.functional.constraint.ConstraintFact;
import com.polyauth.service.functional.constraint.ConstraintType;
import com.polyauth.service.functional.constraint.RelationScope;
import com.polyauth.service.port.constraint.RelationConstraintData;
import com.polyauth.service.port.constraint.RelationConstraintUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * DDD 后端的 RBAC2 关系约束用例。
 *
 * <p>用例层负责校验与异常翻译；约束事实与求值规则复用函数式核心。
 */
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.backend-strategy", havingValue = "ddd")
public class RelationConstraintManagementUseCase implements RelationConstraintUseCase {

    private final RelationConstraintPort constraintStore;

    @Override
    public List<RelationConstraintData> list(RelationScope scope) {
        List<ConstraintFact> facts = constraintStore.findAll();
        return facts.stream()
                .filter(fact -> scope == null || fact.scope() == scope)
                .map(RelationConstraintData::from)
                .toList();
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
            throw new UseCaseException(ApplicationErrorCode.PARAM_INVALID, invalid);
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
            throw new UseCaseException(ApplicationErrorCode.PARAM_INVALID, "约束 ID 非法");
        }
        constraintStore.delete(constraintId);
    }
}
