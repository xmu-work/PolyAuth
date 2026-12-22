package com.polyauth.infrastructure.persistence.constraint;

import com.polyauth.infrastructure.persistence.constraint.entity.RelationConstraintEntity;
import com.polyauth.infrastructure.persistence.constraint.entity.RelationConstraintItemEntity;
import com.polyauth.infrastructure.persistence.constraint.repository.RelationConstraintItemJpaRepository;
import com.polyauth.infrastructure.persistence.constraint.repository.RelationConstraintJpaRepository;
import com.polyauth.service.ddd.application.port.RelationConstraintPort;
import com.polyauth.service.functional.constraint.ConstraintFact;
import com.polyauth.service.functional.constraint.ConstraintType;
import com.polyauth.service.functional.constraint.RelationScope;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 基于 Spring Data JPA 的关系约束存储。
 *
 * <p>只做事实读写，不包含业务校验；结构化与 DDD 两种后端共享同一组表、
 * 同一 JPA 实体/仓储与同一套约束语义。
 */
@Repository
@RequiredArgsConstructor
public class JpaRelationConstraintStore
        implements RelationConstraintStore, RelationConstraintPort {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(JpaRelationConstraintStore.class);

    private final RelationConstraintJpaRepository constraintRepository;
    private final RelationConstraintItemJpaRepository itemRepository;

    @Override
    public List<ConstraintFact> loadFacts(RelationScope scope) {
        List<ConstraintFact> facts = new ArrayList<>();
        try {
            facts.addAll(findByScope(scope));
            if (scope == RelationScope.USER_ROLE) {
                facts.addAll(loadLegacyExclusions());
            }
        } catch (DataAccessException exception) {
            // 尚未执行升级脚本时约束表不存在：不阻断主流程，历史互斥仍可生效。
            LOGGER.warn("关系约束表不可用，跳过 RBAC2 约束检查: {}", exception.getMessage());
        }
        return List.copyOf(facts);
    }

    @Override
    public List<ConstraintFact> findAll() {
        return constraintRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(this::toFact)
                .toList();
    }

    @Override
    @Transactional
    public ConstraintFact create(ConstraintFact fact, Long operatorId) {
        RelationConstraintEntity entity = new RelationConstraintEntity();
        entity.setConstraintType(fact.type().name());
        entity.setRelationScope(fact.scope().name());
        entity.setSubjectId(fact.subjectId());
        entity.setMinCount(fact.minCount());
        entity.setMaxCount(fact.maxCount());
        entity.setEnabled(fact.enabled() ? 1 : 0);
        entity.setDescription(fact.description());
        entity.setCreatedBy(operatorId);
        entity.setCreatedAt(LocalDateTime.now());
        RelationConstraintEntity saved = constraintRepository.saveAndFlush(entity);

        for (int index = 0; index < fact.itemIds().size(); index++) {
            RelationConstraintItemEntity item = new RelationConstraintItemEntity();
            item.setConstraintId(saved.getId());
            item.setItemId(fact.itemIds().get(index));
            item.setItemOrder(index);
            itemRepository.save(item);
        }
        return new ConstraintFact(saved.getId(), fact.type(), fact.scope(),
                fact.subjectId(), fact.itemIds(), fact.minCount(), fact.maxCount(),
                fact.enabled(), fact.description());
    }

    @Override
    @Transactional
    public void delete(Long constraintId) {
        if (!constraintRepository.existsById(constraintId)) {
            return;
        }
        itemRepository.deleteByConstraintId(constraintId);
        constraintRepository.deleteById(constraintId);
    }

    private List<ConstraintFact> findByScope(RelationScope scope) {
        return constraintRepository
                .findByRelationScopeOrderByIdAsc(scope.name()).stream()
                .map(this::toFact)
                .toList();
    }

    private ConstraintFact toFact(RelationConstraintEntity entity) {
        return new ConstraintFact(
                entity.getId(),
                ConstraintType.valueOf(entity.getConstraintType()),
                RelationScope.valueOf(entity.getRelationScope()),
                entity.getSubjectId(),
                loadItemIds(entity.getId()),
                entity.getMinCount(),
                entity.getMaxCount(),
                entity.getEnabled() != null && entity.getEnabled() == 1,
                entity.getDescription());
    }

    private List<Long> loadItemIds(Long constraintId) {
        return itemRepository.findByConstraintIdOrderByItemOrderAscIdAsc(constraintId).stream()
                .map(RelationConstraintItemEntity::getItemId)
                .toList();
    }

    /**
     * 历史角色互斥表适配为二元互斥事实，负 ID 避免与新约束主键冲突。
     */
    private List<ConstraintFact> loadLegacyExclusions() {
        return constraintRepository.findLegacyRoleExclusions().stream()
                .map(row -> {
                    Long legacyId = numberToLong(row[0]);
                    Long roleId = numberToLong(row[1]);
                    Long excludedRoleId = numberToLong(row[2]);
                    return new ConstraintFact(
                            -legacyId,
                            ConstraintType.MUTEX,
                            RelationScope.USER_ROLE,
                            null,
                            List.of(roleId, excludedRoleId),
                            null,
                            null,
                            true,
                            "历史角色互斥");
                })
                .toList();
    }

    private Long numberToLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return value == null ? null : Long.valueOf(value.toString());
    }
}
