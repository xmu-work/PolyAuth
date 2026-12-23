/* 文件说明：约束业务服务，实现对应模块的结构化业务规则与事务编排。 */

package com.polyauth.service.structured.constraint;

import com.polyauth.infrastructure.persistence.structured.entity.IamPermission;
import com.polyauth.infrastructure.persistence.structured.entity.IamRole;
import com.polyauth.infrastructure.persistence.structured.entity.IamRolePermission;
import com.polyauth.infrastructure.persistence.structured.entity.IamUser;
import com.polyauth.infrastructure.persistence.structured.entity.IamUserRole;
import com.polyauth.infrastructure.persistence.structured.repository.IamPermissionRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamRolePermissionRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamRoleRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamUserRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamUserRoleRepository;
import com.polyauth.infrastructure.persistence.constraint.RelationConstraintStore;
import com.polyauth.service.common.enums.ErrorCode;
import com.polyauth.service.common.exception.BusinessException;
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

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 结构化后端的 RBAC2 关系约束管理服务。
 *
 * <p>采用事务脚本风格：参数校验、存量违规检查、落库、异常翻译集中在过程内；
 * 约束语义本身由函数式核心承担。
 */
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.backend-strategy", havingValue = "structured", matchIfMissing = true)
public class ConstraintService implements RelationConstraintUseCase {

    private static final String GRANT_ACTIVE = IamUserRole.STATUS_ACTIVE;
    private static final int MAX_EXAMPLES = 3;

    private final RelationConstraintStore constraintStore;
    private final ConstraintEngine constraintEngine;
    private final IamUserRoleRepository userRoleRepository;
    private final IamUserRepository userRepository;
    private final IamRoleRepository roleRepository;
    private final IamRolePermissionRepository rolePermissionRepository;
    private final IamPermissionRepository permissionRepository;

    /**
     * 查询并返回符合条件的业务数据。
     */
    @Override
    public List<RelationConstraintData> list(RelationScope scope) {
        List<ConstraintFact> facts = scope == null
                ? constraintStore.findAll()
                : constraintStore.findAll().stream()
                        .filter(fact -> fact.scope() == scope)
                        .toList();
        return facts.stream().map(RelationConstraintData::from).toList();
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
            throw new BusinessException(ErrorCode.PARAM_INVALID, invalid);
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
            throw new BusinessException(ErrorCode.PARAM_INVALID, "约束 ID 非法");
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
        LocalDateTime now = LocalDateTime.now();
        Map<Long, Set<Long>> heldByUser = new java.util.LinkedHashMap<>();
        if (candidate.subjectId() != null) {
            Set<Long> held = userRoleRepository
                    .findByUserIdAndStatus(candidate.subjectId(), GRANT_ACTIVE).stream()
                    .filter(grant -> isEffective(grant, now))
                    .map(IamUserRole::getRoleId)
                    .filter(itemIds::contains)
                    .collect(Collectors.toSet());
            if (!held.isEmpty()) {
                heldByUser.put(candidate.subjectId(), held);
            }
        } else {
            for (Long roleId : itemIds) {
                for (IamUserRole grant : userRoleRepository.findByRoleId(roleId)) {
                    if (isEffective(grant, now)) {
                        heldByUser.computeIfAbsent(grant.getUserId(),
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
            throw new BusinessException(ErrorCode.RELATION_CONSTRAINT_VIOLATION,
                    "新增互斥约束失败：已有 " + violations
                            + " 名用户同时持有互斥角色，请先去掉其中一个冲突角色后再添加约束。示例："
                            + String.join("；", examples));
        }
        throw new BusinessException(ErrorCode.RELATION_CONSTRAINT_VIOLATION,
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
        Map<Long, Set<Long>> heldByRole = new java.util.LinkedHashMap<>();
        List<IamRolePermission> bindings = candidate.subjectId() != null
                ? rolePermissionRepository.findByRoleId(candidate.subjectId())
                : rolePermissionRepository.findAll();
        for (IamRolePermission binding : bindings) {
            if (itemIds.contains(binding.getPermissionId())) {
                heldByRole.computeIfAbsent(binding.getRoleId(),
                        key -> new java.util.HashSet<>()).add(binding.getPermissionId());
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
            throw new BusinessException(ErrorCode.RELATION_CONSTRAINT_VIOLATION,
                    "新增互斥约束失败：已有 " + violations
                            + " 个角色同时绑定互斥权限，请先去掉其中一个冲突权限后再添加约束。示例："
                            + String.join("；", examples));
        }
        throw new BusinessException(ErrorCode.RELATION_CONSTRAINT_VIOLATION,
                "新增共现约束失败：已有 " + violations
                        + " 个角色缺少共现权限，请先补上前置权限，或收回依赖该前置条件的权限后再添加约束。示例："
                        + String.join("；", examples));
    }

    private boolean isEffective(IamUserRole grant, LocalDateTime now) {
        if (!GRANT_ACTIVE.equals(grant.getStatus())) {
            return false;
        }
        boolean started = grant.getEffectiveTime() == null
                || !grant.getEffectiveTime().isAfter(now);
        boolean notExpired = grant.getExpireTime() == null
                || grant.getExpireTime().isAfter(now);
        return started && notExpired;
    }

    private String userLabel(Long userId) {
        return userRepository.findById(userId)
                .map(IamUser::getUserNo)
                .orElse("未知用户");
    }

    private String roleLabel(Long roleId) {
        return roleRepository.findById(roleId)
                .map(IamRole::getRoleName)
                .orElse("未知角色");
    }

    private String roleLabels(Set<Long> roleIds) {
        Map<Long, String> names = roleRepository.findAllById(roleIds).stream()
                .collect(Collectors.toMap(IamRole::getId, IamRole::getRoleName));
        return roleIds.stream().sorted()
                .map(id -> "角色「" + names.getOrDefault(id, "未知角色") + "」")
                .collect(Collectors.joining("、"));
    }

    private String permissionLabels(Set<Long> permissionIds) {
        Map<Long, String> names = permissionRepository.findAllById(permissionIds).stream()
                .collect(Collectors.toMap(IamPermission::getId, IamPermission::getPermissionName));
        return permissionIds.stream().sorted()
                .map(id -> "权限「" + names.getOrDefault(id, "未知权限") + "」")
                .collect(Collectors.joining("、"));
    }
}
