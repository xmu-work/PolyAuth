/* 文件说明：RelationConstraintManagement用例，负责协调领域对象与仓储端口并编排完整业务流程。 */

package com.polyauth.service.ddd.application.usecase;

import com.polyauth.service.ddd.application.exception.ApplicationErrorCode;
import com.polyauth.service.ddd.application.exception.UseCaseException;
import com.polyauth.service.ddd.application.port.RelationConstraintPort;
import com.polyauth.service.ddd.domain.model.PermissionNode;
import com.polyauth.service.ddd.domain.model.Role;
import com.polyauth.service.ddd.domain.model.RoleGrant;
import com.polyauth.service.ddd.domain.model.RolePermissionGrant;
import com.polyauth.service.ddd.domain.model.UserAccount;
import com.polyauth.service.ddd.domain.repository.PermissionAdministrationRepository;
import com.polyauth.service.ddd.domain.repository.RoleGrantRepository;
import com.polyauth.service.ddd.domain.repository.RolePermissionRepository;
import com.polyauth.service.ddd.domain.repository.RoleRepository;
import com.polyauth.service.ddd.domain.repository.UserAccountRepository;
import com.polyauth.service.functional.constraint.ConstraintContext;
import com.polyauth.service.functional.constraint.ConstraintDefinitionValidator;
import com.polyauth.service.functional.constraint.ConstraintEngine;
import com.polyauth.service.functional.constraint.ConstraintFact;
import com.polyauth.service.functional.constraint.ConstraintType;
import com.polyauth.service.functional.constraint.ConstraintViolation;
import com.polyauth.service.functional.constraint.RelationScope;
import com.polyauth.service.port.constraint.RelationConstraintData;
import com.polyauth.service.port.constraint.RelationConstraintUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * DDD 后端的 RBAC2 关系约束用例。
 *
 * <p>用例层负责校验、存量违规检查与异常翻译；约束事实与求值规则复用函数式核心。
 */
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.backend-strategy", havingValue = "ddd")
public class RelationConstraintManagementUseCase implements RelationConstraintUseCase {

    private static final int MAX_EXAMPLES = 3;

    private final RelationConstraintPort constraintStore;
    private final ConstraintEngine constraintEngine;
    private final RoleGrantRepository roleGrantRepository;
    private final RoleRepository roleRepository;
    private final UserAccountRepository userAccountRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final PermissionAdministrationRepository permissionAdministrationRepository;
    private final Clock clock;

    /**
     * 查询并返回符合条件的业务数据。
     */
    @Override
    public List<RelationConstraintData> list(RelationScope scope) {
        List<ConstraintFact> facts = constraintStore.findAll();
        return facts.stream()
                .filter(fact -> scope == null || fact.scope() == scope)
                .map(RelationConstraintData::from)
                .toList();
    }

    /**
     * 创建新的业务对象并返回创建结果。
     */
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
        ConstraintFact candidate = new ConstraintFact(
                null, type, scope, subjectId,
                itemIds == null ? List.of() : itemIds,
                minCount, maxCount, true, description);
        validateExistingAssignments(candidate);
        ConstraintFact saved = constraintStore.create(candidate, operatorId);
        return RelationConstraintData.from(saved);
    }

    /**
     * 删除目标对象或解除对应关系。
     */
    @Override
    @Transactional
    public void delete(Long constraintId, Long operatorId) {
        if (constraintId == null || constraintId <= 0) {
            throw new UseCaseException(ApplicationErrorCode.PARAM_INVALID, "约束 ID 非法");
        }
        constraintStore.delete(constraintId);
    }

    /**
     * 新增互斥/共现约束前检查存量授权，避免新约束直接与已有用户角色/角色权限冲突。
     */
    private void validateExistingAssignments(ConstraintFact candidate) {
        if (candidate.type() != ConstraintType.MUTEX
                && candidate.type() != ConstraintType.COEXISTENCE) {
            return;
        }
        if (candidate.scope() == RelationScope.USER_ROLE) {
            validateExistingUserRoles(candidate);
        } else if (candidate.scope() == RelationScope.ROLE_PERMISSION) {
            validateExistingRolePermissions(candidate);
        }
    }

    /**
     * 检查已有用户的生效角色是否违反新的用户-角色互斥/共现约束。
     */
    private void validateExistingUserRoles(ConstraintFact candidate) {
        Set<Long> itemIds = Set.copyOf(candidate.itemIds());
        if (itemIds.size() < 2) {
            return;
        }
        Instant now = clock.instant();
        Map<Long, Set<Long>> heldByUser = new java.util.LinkedHashMap<>();
        if (candidate.subjectId() != null) {
            Set<Long> held = roleGrantRepository.findByUserId(candidate.subjectId()).stream()
                    .filter(grant -> isEffective(grant, now))
                    .map(RoleGrant::roleId)
                    .filter(itemIds::contains)
                    .collect(Collectors.toSet());
            if (!held.isEmpty()) {
                heldByUser.put(candidate.subjectId(), held);
            }
        } else {
            for (Long roleId : itemIds) {
                for (RoleGrant grant : roleGrantRepository.findByRoleId(roleId)) {
                    if (isEffective(grant, now)) {
                        heldByUser.computeIfAbsent(grant.userId(),
                                key -> new java.util.HashSet<>()).add(roleId);
                    }
                }
            }
        }
        int violations = 0;
        List<String> examples = new ArrayList<>();
        for (Map.Entry<Long, Set<Long>> entry : heldByUser.entrySet()) {
            Set<Long> held = entry.getValue();
            if (candidate.type() == ConstraintType.MUTEX && held.size() < 2) {
                continue;
            }
            List<ConstraintViolation> found = constraintEngine.evaluate(
                    new ConstraintContext(RelationScope.USER_ROLE, entry.getKey(),
                            held, Set.of()),
                    List.of(candidate));
            if (found.isEmpty()) {
                continue;
            }
            violations++;
            if (examples.size() < MAX_EXAMPLES) {
                if (candidate.type() == ConstraintType.MUTEX) {
                    examples.add("用户「" + userLabel(entry.getKey()) + "」同时持有"
                            + roleLabels(held));
                } else {
                    Set<Long> missing = itemIds.stream()
                            .filter(id -> !held.contains(id))
                            .collect(Collectors.toSet());
                    examples.add("用户「" + userLabel(entry.getKey()) + "」持有"
                            + roleLabels(held) + "，但缺少" + roleLabels(missing));
                }
            }
        }
        if (violations == 0) {
            return;
        }
        if (candidate.type() == ConstraintType.MUTEX) {
            throw new UseCaseException(ApplicationErrorCode.RELATION_CONSTRAINT_VIOLATION,
                    "新增互斥约束失败：已有 " + violations
                            + " 名用户同时持有互斥角色，请先去掉其中一个冲突角色后再添加约束。示例："
                            + String.join("；", examples));
        }
        throw new UseCaseException(ApplicationErrorCode.RELATION_CONSTRAINT_VIOLATION,
                "新增共现约束失败：已有 " + violations
                        + " 名用户缺少共现角色，请先补上前置角色，或收回依赖该前置条件的角色后再添加约束。示例："
                        + String.join("；", examples));
    }

    /**
     * 检查已有角色的权限绑定是否违反新的角色-权限互斥/共现约束。
     */
    private void validateExistingRolePermissions(ConstraintFact candidate) {
        Set<Long> itemIds = Set.copyOf(candidate.itemIds());
        if (itemIds.size() < 2) {
            return;
        }
        List<RolePermissionGrant> bindings;
        if (candidate.subjectId() != null) {
            bindings = rolePermissionRepository.findByRoleId(candidate.subjectId());
        } else {
            List<Long> roleIds = roleRepository.findAll().stream()
                    .map(Role::id)
                    .filter(java.util.Objects::nonNull)
                    .toList();
            bindings = roleIds.isEmpty()
                    ? List.of()
                    : rolePermissionRepository.findByRoleIds(roleIds);
        }
        Map<Long, Set<Long>> heldByRole = new java.util.LinkedHashMap<>();
        for (RolePermissionGrant binding : bindings) {
            if (itemIds.contains(binding.permissionId())) {
                heldByRole.computeIfAbsent(binding.roleId(),
                        key -> new java.util.HashSet<>()).add(binding.permissionId());
            }
        }
        int violations = 0;
        List<String> examples = new ArrayList<>();
        for (Map.Entry<Long, Set<Long>> entry : heldByRole.entrySet()) {
            Set<Long> held = entry.getValue();
            if (candidate.type() == ConstraintType.MUTEX && held.size() < 2) {
                continue;
            }
            List<ConstraintViolation> found = constraintEngine.evaluate(
                    new ConstraintContext(RelationScope.ROLE_PERMISSION, entry.getKey(),
                            held, Set.of()),
                    List.of(candidate));
            if (found.isEmpty()) {
                continue;
            }
            violations++;
            if (examples.size() < MAX_EXAMPLES) {
                if (candidate.type() == ConstraintType.MUTEX) {
                    examples.add("角色「" + roleLabel(entry.getKey()) + "」同时绑定"
                            + permissionLabels(held));
                } else {
                    Set<Long> missing = itemIds.stream()
                            .filter(id -> !held.contains(id))
                            .collect(Collectors.toSet());
                    examples.add("角色「" + roleLabel(entry.getKey()) + "」绑定"
                            + permissionLabels(held) + "，但缺少"
                            + permissionLabels(missing));
                }
            }
        }
        if (violations == 0) {
            return;
        }
        if (candidate.type() == ConstraintType.MUTEX) {
            throw new UseCaseException(ApplicationErrorCode.RELATION_CONSTRAINT_VIOLATION,
                    "新增互斥约束失败：已有 " + violations
                            + " 个角色同时绑定互斥权限，请先去掉其中一个冲突权限后再添加约束。示例："
                            + String.join("；", examples));
        }
        throw new UseCaseException(ApplicationErrorCode.RELATION_CONSTRAINT_VIOLATION,
                "新增共现约束失败：已有 " + violations
                        + " 个角色缺少共现权限，请先补上前置权限，或收回依赖该前置条件的权限后再添加约束。示例："
                        + String.join("；", examples));
    }

    private boolean isEffective(RoleGrant grant, Instant now) {
        return grant.status().name().equals("ACTIVE") && grant.isEffective(now);
    }

    private String userLabel(Long userId) {
        return userAccountRepository.findById(userId)
                .map(UserAccount::userNo)
                .orElse("未知用户");
    }

    private String roleLabel(Long roleId) {
        return roleRepository.findById(roleId)
                .map(Role::roleName)
                .orElse("未知角色");
    }

    private String roleLabels(Set<Long> roleIds) {
        Map<Long, String> names = new java.util.HashMap<>();
        for (Long roleId : roleIds) {
            roleRepository.findById(roleId)
                    .ifPresent(role -> names.put(roleId, role.roleName()));
        }
        return roleIds.stream().sorted()
                .map(id -> "角色「" + names.getOrDefault(id, "未知角色") + "」")
                .collect(Collectors.joining("、"));
    }

    private String permissionLabels(Set<Long> permissionIds) {
        Map<Long, String> names = permissionAdministrationRepository
                .findByIds(permissionIds).stream()
                .collect(Collectors.toMap(PermissionNode::id,
                        PermissionNode::permissionName, (left, right) -> left));
        return permissionIds.stream().sorted()
                .map(id -> "权限「" + names.getOrDefault(id, "未知权限") + "」")
                .collect(Collectors.joining("、"));
    }
}
