package com.polyauth.infrastructure.persistence.constraint;

import com.polyauth.service.ddd.application.port.RelationConstraintPort;
import com.polyauth.service.functional.constraint.ConstraintFact;
import com.polyauth.service.functional.constraint.ConstraintType;
import com.polyauth.service.functional.constraint.RelationScope;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 基于 JDBC 的关系约束存储。
 *
 * <p>只做事实读写，不包含业务校验；两种后端共享同一组表与同一套约束语义。
 */
@Repository
@RequiredArgsConstructor
public class JdbcRelationConstraintStore
        implements RelationConstraintStore, RelationConstraintPort {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(JdbcRelationConstraintStore.class);

    private static final String CONSTRAINT_COLUMNS =
            "id, constraint_type, relation_scope, subject_id, min_count, max_count, "
                    + "enabled, description";

    private final JdbcTemplate jdbcTemplate;

    @Override
    public List<ConstraintFact> loadFacts(RelationScope scope) {
        List<ConstraintFact> facts = new ArrayList<>();
        try {
            facts.addAll(findByScope(scope));
        } catch (org.springframework.dao.DataAccessException exception) {
            // 尚未执行升级脚本时约束表不存在：不阻断主流程，历史互斥仍可生效。
            LOGGER.warn("关系约束表不可用，跳过 RBAC2 约束检查: {}", exception.getMessage());
        }
        if (scope == RelationScope.USER_ROLE) {
            facts.addAll(loadLegacyExclusions());
        }
        return List.copyOf(facts);
    }

    @Override
    public List<ConstraintFact> findAll() {
        return jdbcTemplate.query(
                "SELECT " + CONSTRAINT_COLUMNS + " FROM iam_relation_constraint ORDER BY id",
                (resultSet, rowNum) -> mapFact(resultSet.getLong("id"),
                        resultSet.getString("constraint_type"),
                        resultSet.getString("relation_scope"),
                        resultSet.getObject("subject_id", Long.class),
                        resultSet.getObject("min_count", Integer.class),
                        resultSet.getObject("max_count", Integer.class),
                        resultSet.getInt("enabled") == 1,
                        resultSet.getString("description")));
    }

    @Override
    public ConstraintFact create(ConstraintFact fact, Long operatorId) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO iam_relation_constraint "
                            + "(constraint_type, relation_scope, subject_id, min_count, "
                            + "max_count, enabled, description, created_by, created_at) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, NOW())",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, fact.type().name());
            statement.setString(2, fact.scope().name());
            setNullableLong(statement, 3, fact.subjectId());
            setNullableInt(statement, 4, fact.minCount());
            setNullableInt(statement, 5, fact.maxCount());
            statement.setInt(6, fact.enabled() ? 1 : 0);
            statement.setString(7, fact.description());
            setNullableLong(statement, 8, operatorId);
            return statement;
        }, keyHolder);
        long constraintId = keyHolder.getKey() == null ? 0L : keyHolder.getKey().longValue();
        for (int index = 0; index < fact.itemIds().size(); index++) {
            jdbcTemplate.update(
                    "INSERT INTO iam_relation_constraint_item "
                            + "(constraint_id, item_id, item_order) VALUES (?, ?, ?)",
                    constraintId, fact.itemIds().get(index), index);
        }
        return new ConstraintFact(constraintId, fact.type(), fact.scope(),
                fact.subjectId(), fact.itemIds(), fact.minCount(), fact.maxCount(),
                fact.enabled(), fact.description());
    }

    @Override
    public void delete(Long constraintId) {
        jdbcTemplate.update("DELETE FROM iam_relation_constraint WHERE id = ?", constraintId);
    }

    private List<ConstraintFact> findByScope(RelationScope scope) {
        return jdbcTemplate.query(
                "SELECT " + CONSTRAINT_COLUMNS + " FROM iam_relation_constraint "
                        + "WHERE relation_scope = ? ORDER BY id",
                (resultSet, rowNum) -> {
                    long id = resultSet.getLong("id");
                    return mapFact(id,
                            resultSet.getString("constraint_type"),
                            resultSet.getString("relation_scope"),
                            resultSet.getObject("subject_id", Long.class),
                            resultSet.getObject("min_count", Integer.class),
                            resultSet.getObject("max_count", Integer.class),
                            resultSet.getInt("enabled") == 1,
                            resultSet.getString("description"));
                },
                scope.name());
    }

    private ConstraintFact mapFact(Long id, String type, String scope, Long subjectId,
                                   Integer minCount, Integer maxCount, boolean enabled,
                                   String description) {
        return new ConstraintFact(id, ConstraintType.valueOf(type),
                RelationScope.valueOf(scope), subjectId, loadItemIds(id),
                minCount, maxCount, enabled, description);
    }

    private List<Long> loadItemIds(Long constraintId) {
        return jdbcTemplate.query(
                "SELECT item_id FROM iam_relation_constraint_item "
                        + "WHERE constraint_id = ? ORDER BY item_order, id",
                (resultSet, rowNum) -> resultSet.getLong("item_id"),
                constraintId);
    }

    /**
     * 历史角色互斥表适配为二元互斥事实，负 ID 避免与新约束主键冲突。
     */
    private List<ConstraintFact> loadLegacyExclusions() {
        return jdbcTemplate.query(
                "SELECT id, role_id, excluded_role_id FROM iam_role_exclusion "
                        + "ORDER BY id",
                (resultSet, rowNum) -> new ConstraintFact(
                        -resultSet.getLong("id"),
                        ConstraintType.MUTEX,
                        RelationScope.USER_ROLE,
                        null,
                        List.of(resultSet.getLong("role_id"),
                                resultSet.getLong("excluded_role_id")),
                        null,
                        null,
                        true,
                        "历史角色互斥"));
    }

    private void setNullableLong(PreparedStatement statement, int index, Long value)
            throws java.sql.SQLException {
        if (value == null) {
            statement.setNull(index, java.sql.Types.BIGINT);
        } else {
            statement.setLong(index, value);
        }
    }

    private void setNullableInt(PreparedStatement statement, int index, Integer value)
            throws java.sql.SQLException {
        if (value == null) {
            statement.setNull(index, java.sql.Types.INTEGER);
        } else {
            statement.setInt(index, value);
        }
    }
}
