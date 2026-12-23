/* 文件说明：角色业务服务，实现对应模块的结构化业务规则与事务编排。 */

package com.polyauth.service.structured.role;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import com.polyauth.service.port.role.RoleUseCase;

import com.polyauth.service.structured.auth.AuthService;
import com.polyauth.service.structured.decision.DecisionService;
import com.polyauth.service.structured.log.LogService;
import com.polyauth.service.common.enums.AccountStatus;
import com.polyauth.service.common.enums.ErrorCode;
import com.polyauth.service.common.enums.OperationAction;
import com.polyauth.service.common.enums.RoleType;
import com.polyauth.service.common.exception.BusinessException;
import com.polyauth.infrastructure.persistence.structured.entity.IamPermission;
import com.polyauth.infrastructure.persistence.structured.entity.IamRole;
import com.polyauth.infrastructure.persistence.structured.entity.IamRoleExclusion;
import com.polyauth.infrastructure.persistence.structured.entity.IamRoleParent;
import com.polyauth.infrastructure.persistence.structured.entity.IamRolePermission;
import com.polyauth.infrastructure.persistence.structured.entity.IamUser;
import com.polyauth.infrastructure.persistence.structured.entity.IamUserRole;
import com.polyauth.infrastructure.persistence.structured.repository.IamPermissionRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamRolePermissionRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamRoleExclusionRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamRoleParentRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamRoleRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamUserRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamUserRoleRepository;
import com.polyauth.api.shared.RequestIdFilter;
import com.polyauth.infrastructure.cache.BusinessLockExecutor;
import com.polyauth.infrastructure.crypto.RelationSignatureService;
import com.polyauth.service.functional.constraint.ConstraintChecker;
import com.polyauth.service.functional.constraint.ConstraintRevocationPlanner;
import com.polyauth.service.functional.constraint.ConstraintViolation;
import com.polyauth.service.functional.constraint.ConstraintViolationFormatter;
import com.polyauth.service.functional.constraint.RelationScope;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 角色能力服务。
 *
 * <p>角色的整个生命周期集中在这里：角色定义、用户-角色授权、角色-前端权限授权。
 * 不再另设 GrantService，避免同一角色能力散落在多个服务中。
 */
@RequiredArgsConstructor
@Service
@ConditionalOnProperty(name = "app.backend-strategy", havingValue = "structured", matchIfMissing = true)
public class RoleService implements RoleUseCase {

    public static final String ROLE_ACTIVE = IamRole.STATUS_ACTIVE;
    public static final String GRANT_ACTIVE = IamUserRole.STATUS_ACTIVE;
    public static final String GRANT_REVOKED = IamUserRole.STATUS_REVOKED;
    /** 所有角色内置的数据查看权限。 */
    public static final long DATA_VIEW_PERMISSION_ID = 10009L;
    public static final long ADMIN_LOGIN_PERMISSION_ID = 10000L;
    public static final String DATA_VIEW_PERMISSION_CODE = "DATA_VIEW";

    private static final int MAX_BATCH_PERMISSIONS = 200;
    /** 内置超级管理员角色编码，禁止删除以避免管理后台失去入口。 */
    private static final String SUPER_ADMIN_ROLE_CODE = "SUPER_ADMIN";
    /** 角色编码列长度上限，删除时追加归档后缀需截断原编码。 */
    private static final int ROLE_CODE_MAX_LENGTH = 64;

    private final IamRoleRepository roleRepository;
    private final IamUserRepository userRepository;
    private final IamUserRoleRepository userRoleRepository;
    private final IamPermissionRepository permissionRepository;
    private final IamRolePermissionRepository rolePermissionRepository;
    private final IamRoleParentRepository roleParentRepository;
    private final IamRoleExclusionRepository roleExclusionRepository;
    private final DecisionService decisionService;
    private final LogService logService;
    private final RelationSignatureService signatureService;
    private final ConstraintChecker constraintChecker;
    private final BusinessLockExecutor lockExecutor;
    private final TransactionTemplate transactionTemplate;

    /**
     * 创建角色。
     */
    @Transactional
    public IamRole createRole(String roleCode, String roleName, String roleType, String description) {
        return createRole(roleCode, roleName, roleType, description, List.of());
    }

    /**
     * 创建角色并指定多个父角色。
     */
    @Transactional
    public IamRole createRole(String roleCode, String roleName, String roleType, String description,
                              List<Long> parentIds) {
        RoleType.fromCode(roleType);
        String effectiveCode = normalizeRoleCode(roleCode);
        if (roleRepository.findByRoleCode(effectiveCode).isPresent()) {
            throw new BusinessException(ErrorCode.RESOURCE_DUPLICATE, "角色编码已存在: " + effectiveCode);
        }
        List<Long> normalizedParents = normalizeParentIds(parentIds);
        validateParentRoles(normalizedParents);

        LocalDateTime now = LocalDateTime.now();
        IamRole role = new IamRole();
        role.setRoleCode(effectiveCode);
        role.setRoleName(roleName);
        role.setRoleType(roleType);
        // parent_id 保留为首个父角色，用于兼容旧读取方；完整继承关系在 iam_role_parent。
        role.setParentId(normalizedParents.isEmpty() ? null : normalizedParents.get(0));
        role.setDescription(description);
        role.setStatus(ROLE_ACTIVE);
        role.setIsDeleted(0);
        role.setCreatedAt(now);
        role.setUpdatedAt(now);
        IamRole saved = roleRepository.save(role);
        replaceRoleParents(saved.getId(), normalizedParents, now);
        ensureBuiltinDataViewPermission(saved.getId(), now);
        ensureBuiltinLoginPermission(saved.getId(), now);
        return saved;
    }

    /**
     * 规范化角色编码。
     */
    private String normalizeRoleCode(String roleCode) {
        if (roleCode != null && !roleCode.isBlank()) {
            return roleCode.trim();
        }
        for (int attempt = 0; attempt < 10; attempt++) {
            String generated = "ROLE_"
                    + UUID.randomUUID().toString().replace("-", "")
                    .substring(0, 12).toUpperCase(Locale.ROOT);
            if (roleRepository.findByRoleCode(generated).isEmpty()) {
                return generated;
            }
        }
        throw new BusinessException(ErrorCode.RESOURCE_DUPLICATE, "角色编码生成失败，请重试");
    }

    /**
     * 创建角色并指定单个父角色（兼容旧调用）。
     */
    @Transactional
    public IamRole createRole(String roleCode, String roleName, String roleType, String description,
                              Long parentId) {
        return createRole(roleCode, roleName, roleType, description,
                parentId == null ? List.of() : List.of(parentId));
    }

    /**
     * 修改角色基础信息和多个父角色。
     *
     * <p>锁必须包住整个数据库事务：先提交再释放锁，避免后一个请求在提交前读到旧数据。
     */
    @CacheEvict(value = {"permissionIds", "userRoleCodes"}, allEntries = true)
    public IamRole updateRole(Long roleId, String roleName, String description, String status,
                              List<Long> parentIds, Long operatorId) {
        return lockExecutor.execute("role:update:" + roleId,
                () -> transactionTemplate.execute(statusHolder ->
                        updateRoleLocked(roleId, roleName, description, status, parentIds, operatorId)));
    }

    /**
     * 修改角色并指定单个父角色（兼容旧调用）。
     */
    @Transactional
    public IamRole updateRole(Long roleId, String roleName, String description, String status,
                              Long parentId, Long operatorId) {
        return updateRole(roleId, roleName, description, status,
                parentId == null ? List.of() : List.of(parentId), operatorId);
    }

    /**
     * 在角色级锁内完成角色更新。
     */
    private IamRole updateRoleLocked(Long roleId, String roleName, String description, String status,
                                     List<Long> parentIds, Long operatorId) {
        IamRole role = getRole(roleId);
        List<Long> normalizedParents = normalizeParentIds(parentIds);
        if (normalizedParents.contains(roleId)) {
            throw new BusinessException(ErrorCode.ROLE_INHERIT_CYCLE, "角色不能继承自身");
        }
        validateParentRoles(normalizedParents);
        if (wouldCreateCycle(roleId, normalizedParents)) {
            throw new BusinessException(ErrorCode.ROLE_INHERIT_CYCLE, "角色继承关系不能成环");
        }
        if (status != null && !ROLE_ACTIVE.equals(status) && !IamRole.STATUS_DISABLED.equals(status)) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "角色状态必须为 ACTIVE 或 DISABLED");
        }

        Map<String, Object> before = roleSnapshot(role);
        if (roleName != null && !roleName.isBlank()) {
            role.setRoleName(roleName);
        }
        role.setDescription(description);
        role.setParentId(normalizedParents.isEmpty() ? null : normalizedParents.get(0));
        if (status != null) {
            role.setStatus(status);
        }
        role.setUpdatedAt(LocalDateTime.now());
        role.setUpdatedBy(operatorId);
        IamRole saved = roleRepository.save(role);
        LocalDateTime now = svSavedAt(saved);
        replaceRoleParents(roleId, normalizedParents, now);
        ensureBuiltinDataViewPermission(roleId, now);
        recordPermissionChange(operatorId, "UPDATE_ROLE", "role:" + roleId,
                before, roleSnapshot(saved));
        return saved;
    }

    /**
     * 删除角色（软删除）。
     *
     * <p>仍被有效授予给用户时拒绝删除；删除时释放继承边、清理权限绑定与互斥关系，
     * 并将角色编码归档重命名以释放唯一键，便于后续重建同编码角色。
     */
    @CacheEvict(value = {"permissionIds", "userRoleCodes"}, allEntries = true)
    public void deleteRole(Long roleId, Long operatorId) {
        lockExecutor.execute("role:delete:" + roleId,
                () -> transactionTemplate.execute(statusHolder -> {
                    deleteRoleLocked(roleId, operatorId);
                    return null;
                }));
    }

    /**
     * 在角色级锁内完成角色软删除与关联数据清理。
     */
    private void deleteRoleLocked(Long roleId, Long operatorId) {
        IamRole role = getRole(roleId);
        if (SUPER_ADMIN_ROLE_CODE.equals(role.getRoleCode())) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "内置超级管理员角色不能删除");
        }
        boolean hasActiveGrant = userRoleRepository.findByRoleId(roleId).stream()
                .anyMatch(grant -> GRANT_ACTIVE.equals(grant.getStatus()));
        if (hasActiveGrant) {
            throw new BusinessException(ErrorCode.PARAM_INVALID,
                    "角色仍分配给用户，请先回收全部授权后再删除");
        }
        Map<String, Object> before = roleSnapshot(role);
        roleParentRepository.deleteByRoleId(roleId);
        roleParentRepository.deleteByParentId(roleId);
        rolePermissionRepository.deleteAll(rolePermissionRepository.findByRoleId(roleId));
        roleExclusionRepository.deleteAll(
                roleExclusionRepository.findByRoleIdOrExcludedRoleId(roleId, roleId));
        LocalDateTime now = LocalDateTime.now();
        role.setIsDeleted(1);
        role.setStatus(IamRole.STATUS_DISABLED);
        role.setRoleCode(archivedRoleCode(role.getRoleCode(), roleId));
        role.setUpdatedAt(now);
        role.setUpdatedBy(operatorId);
        roleRepository.save(role);
        recordPermissionChange(operatorId, "DELETE_ROLE", "role:" + roleId, before, null);
    }

    /**
     * 生成删除后归档的角色编码，保留原始编码可读前缀并追加唯一后缀。
     */
    private String archivedRoleCode(String roleCode, Long roleId) {
        String suffix = "__DEL_" + roleId;
        String base = roleCode == null ? "" : roleCode;
        int maxBaseLength = Math.max(0, ROLE_CODE_MAX_LENGTH - suffix.length());
        if (base.length() > maxBaseLength) {
            base = base.substring(0, maxBaseLength);
        }
        return base + suffix;
    }

    /**
     * 所有角色内置数据查看权限；权限节点尚未迁移时静默跳过。
     */
    private void ensureBuiltinDataViewPermission(Long roleId, LocalDateTime now) {
        if (roleId == null
                || rolePermissionRepository.findByRoleIdAndPermissionId(
                        roleId, DATA_VIEW_PERMISSION_ID).isPresent()) {
            return;
        }
        boolean permissionExists = permissionRepository.findById(DATA_VIEW_PERMISSION_ID)
                .filter(permission -> permission.getIsDeleted() == 0)
                .isPresent();
        if (!permissionExists) {
            return;
        }
        IamRolePermission binding = new IamRolePermission();
        binding.setRoleId(roleId);
        binding.setPermissionId(DATA_VIEW_PERMISSION_ID);
        binding.setAllowedAction(OperationAction.VIEW.getCode());
        binding.setSignature(signatureService.signRolePermission(
                roleId, DATA_VIEW_PERMISSION_ID, OperationAction.VIEW.getCode()));
        binding.setCreatedAt(now);
        rolePermissionRepository.save(binding);
    }

    /**
     * 所有角色内置登录管理后台权限（ADMIN_LOGIN）；权限节点尚未迁移时静默跳过。
     */
    private void ensureBuiltinLoginPermission(Long roleId, LocalDateTime now) {
        if (roleId == null
                || rolePermissionRepository.findByRoleIdAndPermissionId(
                        roleId, ADMIN_LOGIN_PERMISSION_ID).isPresent()) {
            return;
        }
        boolean permissionExists = permissionRepository.findById(ADMIN_LOGIN_PERMISSION_ID)
                .filter(permission -> permission.getIsDeleted() == 0)
                .isPresent();
        if (!permissionExists) {
            return;
        }
        IamRolePermission binding = new IamRolePermission();
        binding.setRoleId(roleId);
        binding.setPermissionId(ADMIN_LOGIN_PERMISSION_ID);
        binding.setAllowedAction(OperationAction.ALL.getCode());
        binding.setSignature(signatureService.signRolePermission(
                roleId, ADMIN_LOGIN_PERMISSION_ID, OperationAction.ALL.getCode()));
        binding.setCreatedAt(now);
        rolePermissionRepository.save(binding);
    }

    /**
     * 封装 svSavedAt 对应的辅助计算、转换或状态操作。
     */
    private LocalDateTime svSavedAt(IamRole role) {
        return role.getUpdatedAt() == null ? LocalDateTime.now() : role.getUpdatedAt();
    }

    /**
     * 新建一对角色互斥关系。
     *
     * <p>互斥写同样先持有唯一键锁，再在锁内开启事务并提交。
     */
    public void bindRoleExclusion(Long roleId, Long excludedRoleId, Long operatorId) {
        long firstId = Math.min(roleId, excludedRoleId);
        long secondId = Math.max(roleId, excludedRoleId);
        lockExecutor.execute("role-exclusion:" + firstId + ":" + secondId,
                () -> transactionTemplate.execute(statusHolder -> {
                    bindRoleExclusionLocked(roleId, excludedRoleId, operatorId);
                    return null;
                }));
    }

    /**
     * 在角色互斥唯一键锁内保存互斥关系。
     */
    private Void bindRoleExclusionLocked(Long roleId, Long excludedRoleId, Long operatorId) {
        if (roleId == null || excludedRoleId == null || roleId.equals(excludedRoleId)) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "互斥角色不能相同");
        }
        getRole(roleId);
        getRole(excludedRoleId);
        if (!userRoleRepository.findUserIdsWithBothActiveRoles(roleId, excludedRoleId).isEmpty()) {
            throw new BusinessException(ErrorCode.ROLE_EXCLUSION_CONFLICT,
                    "已有用户同时拥有这两个角色，请先回收冲突授权");
        }
        Long first = Math.min(roleId, excludedRoleId);
        Long second = Math.max(roleId, excludedRoleId);
        if (roleExclusionRepository.findByRoleIdAndExcludedRoleId(first, second).isPresent()) {
            throw new BusinessException(ErrorCode.RESOURCE_DUPLICATE, "角色互斥关系已存在");
        }
        IamRoleExclusion exclusion = new IamRoleExclusion();
        exclusion.setRoleId(first);
        exclusion.setExcludedRoleId(second);
        exclusion.setCreatedBy(operatorId);
        exclusion.setCreatedAt(LocalDateTime.now());
        roleExclusionRepository.save(exclusion);
        recordPermissionChange(operatorId, "BIND_ROLE_EXCLUSION", "role:" + first + "/exclude:" + second,
                null, Map.of("roleId", first, "excludedRoleId", second));
        return null;
    }

    /**
     * 删除一对角色互斥关系。
     */
    @Transactional
    public void unbindRoleExclusion(Long roleId, Long excludedRoleId, Long operatorId) {
        Long first = Math.min(roleId, excludedRoleId);
        Long second = Math.max(roleId, excludedRoleId);
        IamRoleExclusion exclusion = roleExclusionRepository
                .findByRoleIdAndExcludedRoleId(first, second)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND, "角色互斥关系不存在"));
        roleExclusionRepository.delete(exclusion);
        recordPermissionChange(operatorId, "UNBIND_ROLE_EXCLUSION", "role:" + first + "/exclude:" + second,
                Map.of("roleId", first, "excludedRoleId", second), null);
    }

    /**
     * 查询角色的全部互斥关系。
     */
    public List<Long> listRoleExclusions(Long roleId) {
        getRole(roleId);
        return roleExclusionRepository.findByRoleIdOrExcludedRoleId(roleId, roleId).stream()
                .map(item -> roleId.equals(item.getRoleId()) ? item.getExcludedRoleId() : item.getRoleId())
                .distinct()
                .sorted()
                .toList();
    }

    /**
     * 获取角色。
     */
    public IamRole getRole(Long roleId) {
        return roleRepository.findById(roleId)
                .filter(this::isFunctionRole)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "角色不存在: " + roleId));
    }

    /**
     * 查询角色。
     */
    public List<IamRole> listRoles() {
        return roleRepository.findAll().stream().filter(this::isFunctionRole).toList();
    }

    /**
     * 为用户授予角色。一个用户在同一时刻可以拥有多个角色。
     *
     * <p>授予的唯一键锁在外层，事务在锁内执行，确保锁释放时数据已经提交。
     */
    @CacheEvict(value = {"permissionIds", "userRoleCodes"}, allEntries = true)
    public IamUserRole grantRole(Long userId, Long roleId, LocalDateTime expireTime,
                                 Long grantBy, String grantReason) {
        return lockExecutor.execute("role:grant:user:" + userId,
                () -> transactionTemplate.execute(statusHolder ->
                        grantRoleLocked(userId, roleId, expireTime, grantBy, grantReason,
                                Set.of(roleId))));
    }

    /**
     * 在用户与角色唯一键锁内完成授予或恢复。
     *
     * @param proposedRoles 本次批量授予涉及的完整角色集合，用于共现约束一次性求值
     */
    private IamUserRole grantRoleLocked(Long userId, Long roleId, LocalDateTime expireTime,
                                        Long grantBy, String grantReason,
                                        Set<Long> proposedRoles) {
        IamUser user = userRepository.findById(userId)
                .filter(u -> u.getIsDeleted() == 0)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "用户不存在: " + userId));
        if (!AccountStatus.NORMAL.getCode().equals(user.getAccountStatus())) {
            throw new BusinessException(ErrorCode.TARGET_USER_ABNORMAL, "用户非正常状态，不能授权: " + userId);
        }

        IamRole role = getRole(roleId);
        if (!ROLE_ACTIVE.equals(role.getStatus())) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "角色已停用: " + roleId);
        }

        // 统一截断到秒：iam_user_role 的时间列为 DATETIME，签名需与落库精度一致
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        if (expireTime != null) {
            expireTime = expireTime.truncatedTo(ChronoUnit.SECONDS);
        }
        if (expireTime != null && !expireTime.isAfter(now)) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "失效时间必须晚于当前时间");
        }

        IamUserRole grant = userRoleRepository.findByUserIdAndRoleId(userId, roleId).orElse(null);
        if (grant != null && GRANT_ACTIVE.equals(grant.getStatus())) {
            throw new BusinessException(ErrorCode.GRANT_DUPLICATE);
        }
        checkRoleExclusions(userId, proposedRoles);
        checkRelationConstraints(userId, proposedRoles);
        Map<String, Object> before = grant == null ? null : grantSnapshot(grant);
        if (grant == null) {
            grant = new IamUserRole();
            grant.setUserId(userId);
            grant.setRoleId(roleId);
            grant.setCreatedAt(now);
        }
        grant.setEffectiveTime(now);
        grant.setExpireTime(expireTime);
        grant.setGrantBy(grantBy);
        grant.setGrantReason(grantReason);
        grant.setStatus(GRANT_ACTIVE);
        grant.setUpdatedAt(now);
        grant.setRevokedAt(null);
        grant.setSignature(signatureService.signUserRole(
                grant.getUserId(), grant.getRoleId(), grant.getStatus(),
                grant.getEffectiveTime(), grant.getExpireTime()));
        IamUserRole saved = userRoleRepository.save(grant);
        recordPermissionChange(grantBy, "GRANT_ROLE", "user:" + userId + "/role:" + roleId,
                before, grantSnapshot(saved));
        return saved;
    }

    /**
     * 批量授予角色：同一用户的所有角色在同一把用户级锁与同一事务内完成，
     * 共现约束按“本次授予集合 + 已有有效角色”一次性求值，避免单角色逐个授予时误判。
     */
    @CacheEvict(value = {"permissionIds", "userRoleCodes"}, allEntries = true)
    public void grantRoles(Long userId, List<Long> roleIds, LocalDateTime expireTime,
                           Long grantBy, String grantReason) {
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }
        List<Long> distinctRoleIds = roleIds.stream()
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        if (distinctRoleIds.isEmpty()) {
            return;
        }
        lockExecutor.execute("role:grant:user:" + userId,
                () -> transactionTemplate.execute(statusHolder -> {
                    Set<Long> proposed = new HashSet<>(distinctRoleIds);
                    checkRelationConstraints(userId, proposed);
                    for (Long roleId : distinctRoleIds) {
                        grantRoleLocked(userId, roleId, expireTime, grantBy, grantReason, proposed);
                    }
                    return null;
                }));
    }

    /**
     * 撤销角色。
     */
    @Transactional
    @CacheEvict(value = {"permissionIds", "userRoleCodes"}, allEntries = true)
    public void revokeRole(Long userId, Long roleId, Long operatorId) {
        IamUserRole grant = userRoleRepository.findByUserIdAndRoleId(userId, roleId)
                .filter(g -> GRANT_ACTIVE.equals(g.getStatus()))
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "用户未被授予该角色"));
        List<IamUserRole> activeGrants = userRoleRepository.findByUserIdAndStatus(userId, GRANT_ACTIVE);
        LocalDateTime now = LocalDateTime.now();
        Set<Long> currentRoles = activeGrants.stream()
                .filter(item -> isGrantEffective(item, now))
                .map(IamUserRole::getRoleId)
                .collect(Collectors.toCollection(HashSet::new));
        Set<Long> revokeRoleIds = ConstraintRevocationPlanner.plan(
                RelationScope.USER_ROLE, userId, currentRoles, Set.of(roleId),
                constraintChecker.loadFacts(RelationScope.USER_ROLE));
        Set<Long> remainingRoles = new HashSet<>(currentRoles);
        remainingRoles.removeAll(revokeRoleIds);
        List<ConstraintViolation> violations = constraintChecker.check(
                RelationScope.USER_ROLE, userId, remainingRoles);
        if (!violations.isEmpty()) {
            throw new BusinessException(ErrorCode.RELATION_CONSTRAINT_VIOLATION,
                    formatConstraintViolation(violations.get(0), true));
        }
        Set<Long> revoked = new HashSet<>();
        for (IamUserRole activeGrant : activeGrants) {
            if (revokeRoleIds.contains(activeGrant.getRoleId())
                    && revoked.add(activeGrant.getRoleId())) {
                revokeGrant(activeGrant, operatorId);
            }
        }
        if (revoked.add(roleId)) {
            revokeGrant(grant, operatorId);
        }
    }

    /**
     * 撤销全部角色。
     */
    @Transactional
    public void revokeAllRoles(Long userId) {
        revokeAllRoles(userId, null);
    }

    /**
     * 撤销全部角色。
     */
    @Transactional
    @CacheEvict(value = {"permissionIds", "userRoleCodes"}, allEntries = true)
    public void revokeAllRoles(Long userId, Long operatorId) {
        userRoleRepository.findByUserIdAndStatus(userId, GRANT_ACTIVE)
                .forEach(grant -> revokeGrant(grant, operatorId));
    }

    /**
     * 获取用户角色。
     */
    public List<IamUserRole> getUserRoles(Long userId) {
        return userRoleRepository.findByUserId(userId).stream()
                .map(this::verifyGrant)
                .toList();
    }

    /**
     * 获取角色用户。
     */
    public List<IamUserRole> getRoleUsers(Long roleId) {
        return userRoleRepository.findByRoleId(roleId).stream()
                .map(this::verifyGrant)
                .toList();
    }

    /**
     * 为角色授予前端菜单/按钮权限。
     */
    @Transactional
    @CacheEvict(value = {"permissionIds", "userRoleCodes"}, allEntries = true)
    public void bindRolePermissions(Long roleId, List<Long> permissionIds,
                                    String allowedAction, Long createdBy) {
        if (permissionIds == null || permissionIds.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAM_MISSING, "权限列表不能为空");
        }
        if (permissionIds.size() > MAX_BATCH_PERMISSIONS) {
            throw new BusinessException(ErrorCode.PARAM_INVALID,
                    "单次授权权限数量不能超过 " + MAX_BATCH_PERMISSIONS);
        }
        IamRole role = getRole(roleId);
        if (!ROLE_ACTIVE.equals(role.getStatus())) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "角色已停用: " + roleId);
        }
        OperationAction.fromCode(allowedAction);

        Set<Long> bound = rolePermissionRepository.findByRoleId(roleId).stream()
                .map(IamRolePermission::getPermissionId)
                .collect(Collectors.toSet());
        Set<Long> before = new HashSet<>(bound);
        Set<Long> desired = new HashSet<>(bound);
        desired.addAll(permissionIds);
        checkRolePermissionConstraints(roleId, desired);
        LocalDateTime now = LocalDateTime.now();
        for (Long permissionId : permissionIds) {
            IamPermission permission = permissionRepository.findById(permissionId)
                    .filter(p -> p.getIsDeleted() == 0)
                    .orElseThrow(() -> new BusinessException(
                            ErrorCode.RESOURCE_NOT_FOUND, "权限不存在: " + permissionId));
            if (!ROLE_ACTIVE.equals(permission.getStatus())) {
                throw new BusinessException(ErrorCode.PARAM_INVALID, "权限已停用: " + permissionId);
            }
            if (!bound.add(permissionId)) {
                continue;
            }
            IamRolePermission binding = new IamRolePermission();
            binding.setRoleId(roleId);
            binding.setPermissionId(permissionId);
            binding.setAllowedAction(allowedAction);
            binding.setSignature(signatureService.signRolePermission(
                    roleId, permissionId, allowedAction));
            binding.setCreatedAt(now);
            binding.setCreatedBy(createdBy);
            rolePermissionRepository.save(binding);
        }
        Set<Long> after = currentPermissionIds(roleId);
        if (!before.equals(after)) {
            recordPermissionChange(createdBy, "BIND_ROLE_PERMISSION", "role:" + roleId,
                    permissionSnapshot(roleId, before, allowedAction),
                    permissionSnapshot(roleId, after, allowedAction));
        }
    }

    /**
     * 解绑角色权限。
     */
    @Transactional
    @CacheEvict(value = {"permissionIds", "userRoleCodes"}, allEntries = true)
    public void unbindRolePermissions(Long roleId, List<Long> permissionIds, Long operatorId) {
        if (permissionIds != null && permissionIds.contains(DATA_VIEW_PERMISSION_ID)) {
            throw new BusinessException(ErrorCode.PARAM_INVALID,
                    "数据查看为所有角色内置权限，不能取消");
        }
        Set<Long> before = currentPermissionIds(roleId);
        rolePermissionRepository.findByRoleId(roleId).stream()
                .filter(rp -> permissionIds.contains(rp.getPermissionId()))
                .forEach(rolePermissionRepository::delete);
        Set<Long> after = currentPermissionIds(roleId);
        checkRolePermissionConstraints(roleId, after);
        if (!before.equals(after)) {
            recordPermissionChange(operatorId, "UNBIND_ROLE_PERMISSION", "role:" + roleId,
                    permissionSnapshot(roleId, before, null),
                    permissionSnapshot(roleId, after, null));
        }
    }

    /**
     * 获取角色权限。
     */
    public List<IamRolePermission> getRolePermissions(Long roleId) {
        return rolePermissionRepository.findByRoleId(roleId).stream()
                .map(this::verifyRolePermission)
                .toList();
    }

    /**
     * 撤销授权。
     */
    private void revokeGrant(IamUserRole grant, Long operatorId) {
        Map<String, Object> before = grantSnapshot(grant);
        grant.setStatus(GRANT_REVOKED);
        grant.setUpdatedAt(LocalDateTime.now());
        grant.setRevokedAt(LocalDateTime.now());
        grant.setSignature(signatureService.signUserRole(
                grant.getUserId(), grant.getRoleId(), grant.getStatus(),
                grant.getEffectiveTime(), grant.getExpireTime()));
        IamUserRole saved = userRoleRepository.save(grant);
        recordPermissionChange(operatorId, "REVOKE_ROLE",
                "user:" + saved.getUserId() + "/role:" + saved.getRoleId(),
                before, grantSnapshot(saved));
    }

    /**
     * 判断当前对象是否满足 isFunctionRole 所描述的条件。
     */
    private boolean isFunctionRole(IamRole role) {
        return role.getIsDeleted() == 0
                && RoleType.FUNC.getCode().equals(role.getRoleType());
    }

    /**
     * 封装与当前权限标识相关的辅助处理能力。
     */
    private Set<Long> currentPermissionIds(Long roleId) {
        return rolePermissionRepository.findByRoleId(roleId).stream()
                .map(IamRolePermission::getPermissionId)
                .collect(Collectors.toSet());
    }

    /**
     * 授予快照。
     */
    private Map<String, Object> grantSnapshot(IamUserRole grant) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("grantId", grant.getId());
        snapshot.put("userId", grant.getUserId());
        snapshot.put("roleId", grant.getRoleId());
        snapshot.put("effectiveTime", grant.getEffectiveTime());
        snapshot.put("expireTime", grant.getExpireTime());
        snapshot.put("status", grant.getStatus());
        snapshot.put("grantReason", grant.getGrantReason());
        return snapshot;
    }

    /**
     * 封装与权限快照相关的辅助处理能力。
     */
    private Map<String, Object> permissionSnapshot(Long roleId, Set<Long> permissionIds,
                                                   String allowedAction) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("roleId", roleId);
        snapshot.put("permissionIds", permissionIds.stream().sorted().toList());
        if (allowedAction != null) {
            snapshot.put("allowedAction", allowedAction);
        }
        return snapshot;
    }

    /**
     * 校验用户-角色关系是否满足基数、互斥与共现约束。
     */
    private void checkRelationConstraints(Long userId, Set<Long> proposedRoles) {
        Set<Long> desired = userRoleRepository.findByUserIdAndStatus(userId, GRANT_ACTIVE).stream()
                .filter(grant -> isGrantEffective(grant, LocalDateTime.now()))
                .map(IamUserRole::getRoleId)
                .collect(Collectors.toCollection(HashSet::new));
        desired.addAll(proposedRoles);
        List<ConstraintViolation> violations = constraintChecker.check(
                RelationScope.USER_ROLE, userId, desired);
        if (!violations.isEmpty()) {
            throw new BusinessException(ErrorCode.RELATION_CONSTRAINT_VIOLATION,
                    formatConstraintViolation(violations.get(0), true));
        }
    }

    /**
     * 校验角色-权限关系是否满足基数、互斥与共现约束。
     */
    private void checkRolePermissionConstraints(Long roleId, Set<Long> desiredPermissions) {
        List<ConstraintViolation> violations = constraintChecker.check(
                RelationScope.ROLE_PERMISSION, roleId, desiredPermissions);
        if (!violations.isEmpty()) {
            throw new BusinessException(ErrorCode.RELATION_CONSTRAINT_VIOLATION,
                    formatConstraintViolation(violations.get(0), false));
        }
    }

    /**
     * 将约束违规中的目标 ID 转换为角色/权限名称，便于前端直接提示。
     */
    private String formatConstraintViolation(ConstraintViolation violation, boolean roleScope) {
        if (roleScope) {
            Map<Long, String> names = roleRepository.findAllById(violation.relatedItemIds())
                    .stream()
                    .collect(Collectors.toMap(IamRole::getId, IamRole::getRoleName));
            return ConstraintViolationFormatter.format(violation,
                    id -> "角色「" + names.getOrDefault(id, "#" + id) + "」");
        }
        Map<Long, String> names = permissionRepository.findAllById(violation.relatedItemIds())
                .stream()
                .collect(Collectors.toMap(IamPermission::getId, IamPermission::getPermissionName));
        return ConstraintViolationFormatter.format(violation,
                id -> "权限「" + names.getOrDefault(id, "#" + id) + "」");
    }

    /**
     * 校验用户-角色关系签名，失败即拒绝返回被篡改的数据。
     */
    private IamUserRole verifyGrant(IamUserRole grant) {
        boolean trusted = signatureService.verifyUserRole(
                grant.getSignature(), grant.getUserId(), grant.getRoleId(),
                grant.getStatus(), grant.getEffectiveTime(), grant.getExpireTime());
        if (!trusted) {
            throw new BusinessException(ErrorCode.DATA_TAMPERED,
                    "用户-角色关系签名校验失败，数据可能被篡改: " + grant.getId());
        }
        return grant;
    }

    /**
     * 校验角色-权限关系签名。
     */
    private IamRolePermission verifyRolePermission(IamRolePermission binding) {
        boolean trusted = signatureService.verifyRolePermission(
                binding.getSignature(), binding.getRoleId(),
                binding.getPermissionId(), binding.getAllowedAction());
        if (!trusted) {
            throw new BusinessException(ErrorCode.DATA_TAMPERED,
                    "角色-权限关系签名校验失败，数据可能被篡改: " + binding.getId());
        }
        return binding;
    }

    /**
     * 校验待授予角色集合与目标用户已有有效角色之间、以及待授予集合内部是否存在互斥冲突。
     */
    private void checkRoleExclusions(Long userId, Collection<Long> proposedRoles) {
        Set<Long> resulting = userRoleRepository.findByUserIdAndStatus(userId, GRANT_ACTIVE).stream()
                .filter(grant -> isGrantEffective(grant, LocalDateTime.now()))
                .map(IamUserRole::getRoleId)
                .collect(Collectors.toCollection(HashSet::new));
        resulting.addAll(proposedRoles);
        for (Long roleId : proposedRoles) {
            for (IamRoleExclusion exclusion : roleExclusionRepository
                    .findByRoleIdOrExcludedRoleId(roleId, roleId)) {
                Long peerRoleId = roleId.equals(exclusion.getRoleId())
                        ? exclusion.getExcludedRoleId()
                        : exclusion.getRoleId();
                if (resulting.contains(peerRoleId)) {
                    throw new BusinessException(
                            ErrorCode.ROLE_EXCLUSION_CONFLICT,
                            "角色与已授予角色互斥: " + peerRoleId);
                }
            }
        }
    }

    /**
     * 判断用户角色授权是否处于有效期内。
     */
    private boolean isGrantEffective(IamUserRole grant, LocalDateTime now) {
        boolean started = grant.getEffectiveTime() == null || !grant.getEffectiveTime().isAfter(now);
        boolean notExpired = grant.getExpireTime() == null || grant.getExpireTime().isAfter(now);
        return started && notExpired;
    }

    /**
     * 校验父角色存在、启用且未删除。
     */
    private void validateParentRole(Long parentId) {
        IamRole parent = roleRepository.findById(parentId)
                .filter(item -> item.getIsDeleted() == 0)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND, "父角色不存在: " + parentId));
        if (!ROLE_ACTIVE.equals(parent.getStatus())) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "父角色已停用: " + parentId);
        }
    }

    /**
     * 沿全部父角色分支检测设置新父角色后是否形成环。
     */
    private boolean wouldCreateCycle(Long roleId, Collection<Long> parentIds) {
        Set<Long> visited = new HashSet<>();
        List<Long> pending = new ArrayList<>(parentIds);
        while (!pending.isEmpty()) {
            Long cursor = pending.remove(pending.size() - 1);
            if (cursor == null || !visited.add(cursor)) {
                continue;
            }
            if (roleId.equals(cursor)) {
                return true;
            }
            pending.addAll(parentIdsOf(cursor));
        }
        return false;
    }

    /**
     * 读取某个角色的全部父角色；优先使用多继承边，兼容尚未迁移的 parent_id。
     */
    private List<Long> parentIdsOf(Long roleId) {
        List<Long> edges = roleParentRepository.findByRoleId(roleId).stream()
                .map(IamRoleParent::getParentId)
                .toList();
        if (!edges.isEmpty()) {
            return edges;
        }
        return roleRepository.findById(roleId)
                .map(IamRole::getParentId)
                .map(List::of)
                .orElse(List.of());
    }

    /**
     * 规范化上级标识。
     */
    private List<Long> normalizeParentIds(Collection<Long> parentIds) {
        if (parentIds == null || parentIds.isEmpty()) {
            return List.of();
        }
        return parentIds.stream()
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
    }

    /**
     * 校验上级角色。
     */
    private void validateParentRoles(Collection<Long> parentIds) {
        for (Long parentId : parentIds) {
            validateParentRole(parentId);
        }
    }

    /**
     * 替换角色上级。
     */
    private void replaceRoleParents(Long roleId, List<Long> parentIds, LocalDateTime now) {
        roleParentRepository.deleteByRoleId(roleId);
        roleParentRepository.flush();
        if (parentIds.isEmpty()) {
            return;
        }
        List<IamRoleParent> edges = parentIds.stream().map(parentId -> {
            IamRoleParent edge = new IamRoleParent();
            edge.setRoleId(roleId);
            edge.setParentId(parentId);
            edge.setCreatedAt(now);
            return edge;
        }).toList();
        roleParentRepository.saveAll(edges);
    }

    /**
     * 查询角色的全部父角色主键。
     */
    public List<Long> getParentIds(Long roleId) {
        return roleParentRepository.findByRoleId(roleId).stream()
                .map(IamRoleParent::getParentId)
                .sorted()
                .toList();
    }

    /**
     * 批量查询角色的全部父角色主键。
     */
    public Map<Long, List<Long>> getParentIds(Collection<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<Long>> result = new LinkedHashMap<>();
        roleParentRepository.findByRoleIdIn(roleIds).stream()
                .sorted(java.util.Comparator.comparing(IamRoleParent::getRoleId)
                        .thenComparing(IamRoleParent::getParentId))
                .forEach(edge -> result.computeIfAbsent(edge.getRoleId(), key -> new ArrayList<>())
                        .add(edge.getParentId()));
        return result;
    }

    /**
     * 构造角色基础信息快照。
     */
    private Map<String, Object> roleSnapshot(IamRole role) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("roleId", role.getId());
        snapshot.put("roleCode", role.getRoleCode());
        snapshot.put("roleName", role.getRoleName());
        snapshot.put("roleType", role.getRoleType());
        snapshot.put("parentId", role.getParentId());
        snapshot.put("parentIds", role.getId() == null ? List.of() : getParentIds(role.getId()));
        snapshot.put("status", role.getStatus());
        snapshot.put("description", role.getDescription());
        return snapshot;
    }

    /**
     * 封装与记录权限变更相关的辅助处理能力。
     */
    private void recordPermissionChange(Long operatorId, String action, String target,
                                        Object before, Object after) {
        logService.recordPermissionChange(operatorId, AuthService.ADMIN_SYSTEM_CODE,
                action, target, before, after, null, RequestIdFilter.currentRequestId());
    }
}
