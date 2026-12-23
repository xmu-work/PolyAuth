/* 文件说明：角色管理用例，负责协调领域对象与仓储端口并编排完整业务流程。 */

package com.polyauth.service.ddd.application.usecase;

import com.polyauth.service.ddd.application.command.CreateRoleCommand;
import com.polyauth.service.ddd.application.command.GrantRoleCommand;
import com.polyauth.service.ddd.application.command.UpdateRoleCommand;
import com.polyauth.service.ddd.application.exception.ApplicationErrorCode;
import com.polyauth.service.ddd.application.exception.UseCaseException;
import com.polyauth.service.ddd.application.port.AuditTrail;
import com.polyauth.service.ddd.domain.model.AccountStatus;
import com.polyauth.service.ddd.domain.model.OperationAction;
import com.polyauth.service.ddd.domain.model.PermissionFact;
import com.polyauth.service.ddd.domain.model.Role;
import com.polyauth.service.ddd.domain.model.RoleGrant;
import com.polyauth.service.ddd.domain.model.RolePermissionGrant;
import com.polyauth.service.ddd.domain.model.RoleStatus;
import com.polyauth.service.ddd.domain.model.RoleType;
import com.polyauth.service.ddd.domain.model.UserAccount;
import com.polyauth.service.ddd.domain.repository.PermissionCatalogRepository;
import com.polyauth.service.ddd.domain.repository.RoleGrantRepository;
import com.polyauth.service.ddd.domain.repository.RolePermissionRepository;
import com.polyauth.service.ddd.domain.repository.RoleRepository;
import com.polyauth.service.ddd.domain.repository.RoleExclusionRepository;
import com.polyauth.service.ddd.domain.repository.UserAccountRepository;
import com.polyauth.service.ddd.domain.service.RoleHierarchy;
import com.polyauth.service.functional.constraint.ConstraintChecker;
import com.polyauth.service.functional.constraint.ConstraintRevocationPlanner;
import com.polyauth.service.functional.constraint.ConstraintViolation;
import com.polyauth.service.functional.constraint.ConstraintViolationFormatter;
import com.polyauth.service.functional.constraint.RelationScope;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.HashSet;
import java.util.UUID;
import java.util.function.Function;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 角色管理用例编排，负责事务边界之外的领域调用顺序。
 */
@Service
@ConditionalOnProperty(name = "app.backend-strategy", havingValue = "ddd")
@Transactional
public class RoleManagementUseCase {

    private static final String ADMIN_SYSTEM_CODE = "ADMIN";
    /** 所有角色内置的数据查看权限。 */
    public static final long DATA_VIEW_PERMISSION_ID = 10009L;
    public static final long ADMIN_LOGIN_PERMISSION_ID = 10000L;
    private static final Function<Role, Map<String, Object>> ROLE_SNAPSHOT = role -> {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("roleId", role.id());
        snapshot.put("roleCode", role.roleCode());
        snapshot.put("roleName", role.roleName());
        snapshot.put("roleType", role.roleType().name());
        snapshot.put("parentId", role.parentId());
        snapshot.put("parentIds", role.parentIds());
        snapshot.put("status", role.status().name());
        snapshot.put("description", role.description());
        return snapshot;
    };
    private static final Function<RoleGrant, Map<String, Object>> GRANT_SNAPSHOT = grant -> {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("grantId", grant.id());
        snapshot.put("userId", grant.userId());
        snapshot.put("roleId", grant.roleId());
        snapshot.put("effectiveTime", grant.effectiveTime());
        snapshot.put("expireTime", grant.expireTime());
        snapshot.put("status", grant.status().name());
        snapshot.put("grantReason", grant.reason());
        return snapshot;
    };

    private final RoleRepository roleRepository;
    private final UserAccountRepository userRepository;
    private final RoleGrantRepository roleGrantRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final PermissionCatalogRepository permissionCatalogRepository;
    private final RoleExclusionRepository roleExclusionRepository;
    private final PermissionAccessUseCase permissionAccessUseCase;
    private final AuditTrail auditTrail;
    private final ConstraintChecker constraintChecker;
    private final Clock clock;

    /**
     * 注入领域端口和可控时钟。
     */
    public RoleManagementUseCase(RoleRepository roleRepository,
                                 UserAccountRepository userRepository,
                                 RoleGrantRepository roleGrantRepository,
                                 RolePermissionRepository rolePermissionRepository,
                                 PermissionCatalogRepository permissionCatalogRepository,
                                 RoleExclusionRepository roleExclusionRepository,
                                 PermissionAccessUseCase permissionAccessUseCase,
                                 AuditTrail auditTrail,
                                 ConstraintChecker constraintChecker,
                                 Clock clock) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.roleGrantRepository = roleGrantRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.permissionCatalogRepository = permissionCatalogRepository;
        this.roleExclusionRepository = roleExclusionRepository;
        this.permissionAccessUseCase = permissionAccessUseCase;
        this.auditTrail = auditTrail;
        this.constraintChecker = constraintChecker;
        this.clock = clock;
    }

    /**
     * 创建角色。
     */
    public Role createRole(CreateRoleCommand command) {
        String roleCode = resolveRoleCode(command.roleCode());
        if (roleRepository.findByCode(roleCode).isPresent()) {
            throw new UseCaseException(
                    ApplicationErrorCode.RESOURCE_DUPLICATE, "角色编码已存在: " + roleCode);
        }
        RoleType roleType = parseRoleType(command.roleType());
        validateParentRoles(command.parentIds());
        Role role = Role.create(roleCode, command.roleName(), roleType, command.description(),
                command.parentIds(), command.operatorId(), now());
        Role saved = roleRepository.save(role);
        ensureDataViewPermission(saved.id());
        ensureLoginPermission(saved.id(), command.operatorId());
        auditTrail.recordPermissionChange(command.operatorId(), ADMIN_SYSTEM_CODE,
                "CREATE_ROLE", "role:" + saved.id(), null, ROLE_SNAPSHOT.apply(saved));
        return saved;
    }

    /**
     * 解析角色编码。
     */
    private String resolveRoleCode(String roleCode) {
        if (roleCode != null && !roleCode.isBlank()) {
            return roleCode.trim();
        }
        for (int attempt = 0; attempt < 10; attempt++) {
            String generated = "ROLE_"
                    + UUID.randomUUID().toString().replace("-", "")
                    .substring(0, 12).toUpperCase(Locale.ROOT);
            if (roleRepository.findByCode(generated).isEmpty()) {
                return generated;
            }
        }
        throw new UseCaseException(
                ApplicationErrorCode.RESOURCE_DUPLICATE, "角色编码生成失败，请重试");
    }

    /**
     * 确保数据视图权限。
     */
    private void ensureDataViewPermission(Long roleId) {
        boolean exists = permissionCatalogRepository.findFact(DATA_VIEW_PERMISSION_ID).isPresent();
        if (!exists) {
            return;
        }
        boolean bound = rolePermissionRepository.findByRoleId(roleId).stream()
                .anyMatch(item -> item.permissionId().equals(DATA_VIEW_PERMISSION_ID));
        if (!bound) {
            rolePermissionRepository.bind(roleId, DATA_VIEW_PERMISSION_ID,
                    OperationAction.VIEW, null);
        }
    }

    /**
     * 所有角色内置登录管理后台权限（ADMIN_LOGIN）；权限节点尚未迁移时静默跳过。
     */
    private void ensureLoginPermission(Long roleId, Long operatorId) {
        if (roleId == null) {
            return;
        }
        boolean exists = permissionCatalogRepository
                .findFact(ADMIN_LOGIN_PERMISSION_ID).isPresent();
        if (!exists) {
            return;
        }
        boolean bound = rolePermissionRepository.findByRoleId(roleId).stream()
                .anyMatch(item -> item.permissionId().equals(ADMIN_LOGIN_PERMISSION_ID));
        if (!bound) {
            rolePermissionRepository.bind(roleId, ADMIN_LOGIN_PERMISSION_ID,
                    OperationAction.ALL, operatorId);
        }
    }

    /**
     * 更新角色。
     */
    @CacheEvict(value = {"permissionIds", "userRoleCodes"}, allEntries = true)
    public Role updateRole(UpdateRoleCommand command) {
        Role role = requireRole(command.roleId());
        RoleStatus status = parseStatus(command.status());
        validateParentRoles(command.parentIds());
        Map<String, Object> before = ROLE_SNAPSHOT.apply(role);
        try {
            RoleHierarchy.ensureNoCycle(
                    command.roleId(), command.parentIds(), roleRepository::findById);
            role.update(command.roleName(), command.description(), status,
                    command.parentIds(), command.operatorId(), now());
        } catch (com.polyauth.service.ddd.domain.exception.DomainRuleException exception) {
            throw new UseCaseException(
                    ApplicationErrorCode.ROLE_INHERIT_CYCLE, exception.getMessage());
        }
        Role saved = roleRepository.save(role);
        auditTrail.recordPermissionChange(command.operatorId(), ADMIN_SYSTEM_CODE,
                "UPDATE_ROLE", "role:" + saved.id(), before, ROLE_SNAPSHOT.apply(saved));
        return saved;
    }

    /**
     * 删除角色（软删除）。
     *
     * <p>仍被有效授予给用户或属于内置超级管理员时拒绝删除；删除前清理权限绑定与互斥关系。
     */
    @CacheEvict(value = {"permissionIds", "userRoleCodes"}, allEntries = true)
    public void deleteRole(Long roleId, Long operatorId) {
        Role role = requireRole(roleId);
        if ("SUPER_ADMIN".equals(role.roleCode())) {
            throw new UseCaseException(
                    ApplicationErrorCode.PARAM_INVALID, "内置超级管理员角色不能删除");
        }
        boolean hasActiveGrant = roleGrantRepository.findByRoleId(roleId).stream()
                .anyMatch(grant -> grant.status().name().equals("ACTIVE"));
        if (hasActiveGrant) {
            throw new UseCaseException(ApplicationErrorCode.PARAM_INVALID,
                    "角色仍分配给用户，请先回收全部授权后再删除");
        }
        Map<String, Object> before = ROLE_SNAPSHOT.apply(role);
        rolePermissionRepository.findByRoleId(roleId)
                .forEach(item -> rolePermissionRepository.unbind(roleId, item.permissionId()));
        roleExclusionRepository.findByRole(roleId)
                .forEach(item -> roleExclusionRepository.delete(item.id()));
        roleRepository.delete(roleId, operatorId, now());
        auditTrail.recordPermissionChange(operatorId, ADMIN_SYSTEM_CODE,
                "DELETE_ROLE", "role:" + roleId, before, null);
    }

    /**
     * 授予用户角色。
     */
    @CacheEvict(value = {"permissionIds", "userRoleCodes"}, allEntries = true)
    public RoleGrant grantRole(GrantRoleCommand command) {
        UserAccount user = userRepository.findById(command.userId())
                .orElseThrow(() -> new UseCaseException(
                        ApplicationErrorCode.RESOURCE_NOT_FOUND, "用户不存在"));
        if (!user.canAuthenticate()) {
            throw new UseCaseException(
                    ApplicationErrorCode.TARGET_USER_ABNORMAL,
                    "用户状态不允许授权");
        }
        Role role = requireRole(command.roleId());
        if (!role.isActive()) {
            throw new UseCaseException(
                    ApplicationErrorCode.PARAM_INVALID, "角色已停用");
        }
        ensureNoExclusion(command.userId(), command.roleId());
        checkRelationConstraints(command.userId(), command.roleId());
        Instant now = clock.instant();
        if (command.expireTime() != null && !command.expireTime().isAfter(now)) {
            throw new UseCaseException(
                    ApplicationErrorCode.PARAM_INVALID, "失效时间必须晚于当前时间");
        }
        Optional<RoleGrant> existing = roleGrantRepository.findByUserIdAndRoleId(
                command.userId(), command.roleId());
        if (existing.filter(grant -> grant.status().name().equals("ACTIVE")).isPresent()) {
            throw new UseCaseException(
                    ApplicationErrorCode.RESOURCE_DUPLICATE, "重复授权");
        }
        RoleGrant grant = existing
                .map(item -> item.reactivate(now, command.expireTime(),
                        command.grantBy(), command.reason(), now))
                .orElseGet(() -> RoleGrant.grant(
                        command.userId(), command.roleId(), now,
                        command.expireTime(), command.grantBy(),
                        command.reason(), now));
        RoleGrant saved = roleGrantRepository.save(grant);
        auditTrail.recordPermissionChange(command.grantBy(), ADMIN_SYSTEM_CODE,
                "GRANT_ROLE", "user:" + command.userId() + "/role:" + command.roleId(),
                existing.map(GRANT_SNAPSHOT).orElse(null), GRANT_SNAPSHOT.apply(saved));
        return saved;
    }

    /**
     * 批量授予角色：共现/互斥约束按“已有有效角色 + 本次全部待授予角色”一次性求值，
     * 校验通过后在同一事务内保存全部授权。
     */
    @CacheEvict(value = {"permissionIds", "userRoleCodes"}, allEntries = true)
    public List<RoleGrant> grantRoles(Long userId, List<Long> roleIds, Instant expireTime,
                                      Long grantBy, String reason) {
        if (roleIds == null || roleIds.isEmpty()) {
            return List.of();
        }
        List<Long> distinctRoleIds = roleIds.stream()
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        if (distinctRoleIds.isEmpty()) {
            return List.of();
        }
        UserAccount user = userRepository.findById(userId)
                .orElseThrow(() -> new UseCaseException(
                        ApplicationErrorCode.RESOURCE_NOT_FOUND, "用户不存在"));
        if (!user.canAuthenticate()) {
            throw new UseCaseException(
                    ApplicationErrorCode.TARGET_USER_ABNORMAL,
                    "用户状态不允许授权");
        }
        for (Long roleId : distinctRoleIds) {
            Role role = requireRole(roleId);
            if (!role.isActive()) {
                throw new UseCaseException(
                        ApplicationErrorCode.PARAM_INVALID, "角色已停用");
            }
        }
        Instant now = clock.instant();
        if (expireTime != null && !expireTime.isAfter(now)) {
            throw new UseCaseException(
                    ApplicationErrorCode.PARAM_INVALID, "失效时间必须晚于当前时间");
        }
        Set<Long> proposed = new HashSet<>(distinctRoleIds);
        ensureNoExclusions(userId, proposed);
        checkRelationConstraints(userId, proposed);
        List<Map<String, Object>> befores = new java.util.ArrayList<>();
        List<Optional<RoleGrant>> existingGrants = new java.util.ArrayList<>();
        for (Long roleId : distinctRoleIds) {
            Optional<RoleGrant> existing = roleGrantRepository.findByUserIdAndRoleId(userId, roleId);
            if (existing.filter(grant -> grant.status().name().equals("ACTIVE")).isPresent()) {
                throw new UseCaseException(
                        ApplicationErrorCode.RESOURCE_DUPLICATE, "重复授权");
            }
            existingGrants.add(existing);
            befores.add(existing.map(GRANT_SNAPSHOT).orElse(null));
        }
        List<RoleGrant> savedGrants = new java.util.ArrayList<>();
        for (int index = 0; index < distinctRoleIds.size(); index++) {
            Long roleId = distinctRoleIds.get(index);
            Optional<RoleGrant> existing = existingGrants.get(index);
            RoleGrant grant = existing
                    .map(item -> item.reactivate(now, expireTime, grantBy, reason, now))
                    .orElseGet(() -> RoleGrant.grant(
                            userId, roleId, now, expireTime, grantBy, reason, now));
            RoleGrant saved = roleGrantRepository.save(grant);
            auditTrail.recordPermissionChange(grantBy, ADMIN_SYSTEM_CODE,
                    "GRANT_ROLE", "user:" + userId + "/role:" + roleId,
                    befores.get(index), GRANT_SNAPSHOT.apply(saved));
            savedGrants.add(saved);
        }
        return savedGrants;
    }

    /**
     * 查询全部未删除角色。
     */
    public List<Role> listRoles() {
        return roleRepository.findAll();
    }

    /**
     * 查询单个角色。
     */
    public Role getRole(Long roleId) {
        return requireRole(roleId);
    }

    /**
     * 回收用户角色授权。
     */
    @CacheEvict(value = {"permissionIds", "userRoleCodes"}, allEntries = true)
    public void revokeRole(Long userId, Long roleId, Long operatorId) {
        RoleGrant grant = roleGrantRepository.findByUserIdAndRoleId(userId, roleId)
                .filter(item -> item.status().name().equals("ACTIVE"))
                .orElseThrow(() -> new UseCaseException(
                        ApplicationErrorCode.RESOURCE_NOT_FOUND, "用户未被授予该角色"));
        List<RoleGrant> activeGrants = roleGrantRepository.findByUserId(userId).stream()
                .filter(item -> item.status().name().equals("ACTIVE"))
                .toList();
        Set<Long> currentRoles = activeGrants.stream()
                .filter(item -> item.isEffective(clock.instant()))
                .map(RoleGrant::roleId)
                .collect(java.util.stream.Collectors.toCollection(HashSet::new));
        Set<Long> revokeRoleIds = ConstraintRevocationPlanner.plan(
                RelationScope.USER_ROLE, userId, currentRoles, Set.of(roleId),
                constraintChecker.loadFacts(RelationScope.USER_ROLE));
        Set<Long> remainingRoles = new HashSet<>(currentRoles);
        remainingRoles.removeAll(revokeRoleIds);
        List<ConstraintViolation> violations = constraintChecker.check(
                RelationScope.USER_ROLE, userId, remainingRoles);
        if (!violations.isEmpty()) {
            throw new UseCaseException(
                    ApplicationErrorCode.RELATION_CONSTRAINT_VIOLATION,
                    formatRoleViolation(violations.get(0)));
        }
        Set<Long> revoked = new HashSet<>();
        for (RoleGrant activeGrant : activeGrants) {
            if (revokeRoleIds.contains(activeGrant.roleId())
                    && revoked.add(activeGrant.roleId())) {
                revokeGrant(activeGrant, operatorId);
            }
        }
        if (revoked.add(roleId)) {
            revokeGrant(grant, operatorId);
        }
    }

    private void revokeGrant(RoleGrant grant, Long operatorId) {
        Map<String, Object> before = GRANT_SNAPSHOT.apply(grant);
        grant.revoke(clock.instant());
        RoleGrant saved = roleGrantRepository.save(grant);
        auditTrail.recordPermissionChange(operatorId, ADMIN_SYSTEM_CODE,
                "REVOKE_ROLE", "user:" + grant.userId() + "/role:" + grant.roleId(),
                before, GRANT_SNAPSHOT.apply(saved));
    }

    /**
     * 查询用户的角色授权。
     */
    public List<RoleGrant> userAssignments(Long userId) {
        return roleGrantRepository.findByUserId(userId);
    }

    /**
     * 查询角色下的用户分配。
     */
    public List<RoleGrant> roleAssignments(Long roleId) {
        requireRole(roleId);
        return roleGrantRepository.findByRoleId(roleId);
    }

    /**
     * 为角色授予前端菜单或按钮权限。
     */
    @CacheEvict(value = {"permissionIds", "userRoleCodes"}, allEntries = true)
    public void bindPermissions(Long roleId, List<Long> permissionIds,
                                String allowedAction, Long operatorId) {
        Role role = requireRole(roleId);
        if (!role.isActive()) {
            throw new UseCaseException(
                    ApplicationErrorCode.PARAM_INVALID, "角色已停用");
        }
        if (permissionIds == null || permissionIds.isEmpty() || permissionIds.size() > 200) {
            throw new UseCaseException(
                    ApplicationErrorCode.PARAM_INVALID, "权限列表不能为空且不能超过 200 项");
        }
        OperationAction action = parseOperationAction(allowedAction);
        List<Long> before = rolePermissionRepository.findByRoleId(roleId).stream()
                .map(RolePermissionGrant::permissionId)
                .sorted()
                .toList();
        List<PermissionFact> facts = permissionCatalogRepository.findFacts(permissionIds);
        for (Long permissionId : permissionIds) {
            PermissionFact fact = facts.stream()
                    .filter(item -> item.permissionId().equals(permissionId))
                    .findFirst()
                    .orElseThrow(() -> new UseCaseException(
                            ApplicationErrorCode.RESOURCE_NOT_FOUND,
                            "权限不存在: " + permissionId));
            if (!fact.active()) {
                throw new UseCaseException(
                        ApplicationErrorCode.PARAM_INVALID, "权限已停用: " + permissionId);
            }
        }
        Set<Long> desired = new HashSet<>(before);
        desired.addAll(permissionIds);
        checkRolePermissionConstraints(roleId, desired);
        permissionIds.stream().distinct()
                .forEach(permissionId -> rolePermissionRepository.bind(
                        roleId, permissionId, action, operatorId));
        List<Long> after = rolePermissionRepository.findByRoleId(roleId).stream()
                .map(RolePermissionGrant::permissionId)
                .sorted()
                .toList();
        auditTrail.recordPermissionChange(operatorId, ADMIN_SYSTEM_CODE,
                "BIND_ROLE_PERMISSION", "role:" + roleId,
                Map.of("roleId", roleId, "permissionIds", before),
                Map.of("roleId", roleId, "permissionIds", after));
    }

    /**
     * 查询角色直接绑定的前端权限。
     */
    public List<RolePermissionGrant> rolePermissions(Long roleId) {
        requireRole(roleId);
        return rolePermissionRepository.findByRoleId(roleId);
    }

    /**
     * 解除角色与前端权限绑定。
     */
    @CacheEvict(value = {"permissionIds", "userRoleCodes"}, allEntries = true)
    public void unbindPermissions(Long roleId, List<Long> permissionIds,
                                  Long operatorId) {
        if (permissionIds != null && permissionIds.contains(DATA_VIEW_PERMISSION_ID)) {
            throw new UseCaseException(
                    ApplicationErrorCode.PARAM_INVALID, "数据查看为所有角色内置权限，不能取消");
        }
        requireRole(roleId);
        if (permissionIds == null || permissionIds.isEmpty()
                || permissionIds.size() > 200) {
            throw new UseCaseException(
                    ApplicationErrorCode.PARAM_INVALID,
                    "权限列表不能为空且不能超过 200 项");
        }
        List<Long> before = rolePermissionRepository.findByRoleId(roleId).stream()
                .map(RolePermissionGrant::permissionId).sorted().toList();
        permissionIds.stream().distinct()
                .forEach(permissionId -> rolePermissionRepository.unbind(
                        roleId, permissionId));
        List<Long> after = rolePermissionRepository.findByRoleId(roleId).stream()
                .map(RolePermissionGrant::permissionId).sorted().toList();
        checkRolePermissionConstraints(roleId, new HashSet<>(after));
        auditTrail.recordPermissionChange(operatorId, ADMIN_SYSTEM_CODE,
                "UNBIND_ROLE_PERMISSION", "role:" + roleId,
                Map.of("roleId", roleId, "permissionIds", before),
                Map.of("roleId", roleId, "permissionIds", after));
    }

    /**
     * 查询角色互斥关系。
     */
    public List<Long> exclusions(Long roleId) {
        requireRole(roleId);
        return roleExclusionRepository.findByRole(roleId).stream()
                .map(item -> item.peerOf(roleId))
                .distinct()
                .sorted()
                .toList();
    }

    /**
     * 新建角色互斥关系。
     */
    public void bindExclusion(Long roleId, Long excludedRoleId, Long operatorId) {
        if (roleId.equals(excludedRoleId)) {
            throw new UseCaseException(
                    ApplicationErrorCode.PARAM_INVALID, "互斥角色不能相同");
        }
        requireRole(roleId);
        requireRole(excludedRoleId);
        if (roleExclusionRepository.findPair(roleId, excludedRoleId).isPresent()) {
            throw new UseCaseException(
                    ApplicationErrorCode.RESOURCE_DUPLICATE, "角色互斥关系已存在");
        }
        Set<Long> firstUsers = roleGrantRepository.findByRoleId(roleId).stream()
                .filter(grant -> grant.status().name().equals("ACTIVE"))
                .filter(grant -> grant.isEffective(clock.instant()))
                .map(RoleGrant::userId)
                .collect(java.util.stream.Collectors.toSet());
        boolean conflict = roleGrantRepository.findByRoleId(excludedRoleId).stream()
                .filter(grant -> grant.status().name().equals("ACTIVE"))
                .filter(grant -> grant.isEffective(clock.instant()))
                .anyMatch(grant -> firstUsers.contains(grant.userId()));
        if (conflict) {
            throw new UseCaseException(
                    ApplicationErrorCode.ROLE_EXCLUSION_CONFLICT,
                    "已有用户同时拥有这两个角色，请先回收冲突授权");
        }
        com.polyauth.service.ddd.domain.model.RoleExclusion saved =
                roleExclusionRepository.save(
                        com.polyauth.service.ddd.domain.model.RoleExclusion.create(
                                roleId, excludedRoleId, operatorId, now()));
        auditTrail.recordPermissionChange(operatorId, ADMIN_SYSTEM_CODE,
                "BIND_ROLE_EXCLUSION",
                "role:" + saved.roleId() + "/exclude:" + saved.excludedRoleId(),
                null, Map.of("roleId", saved.roleId(),
                        "excludedRoleId", saved.excludedRoleId()));
    }

    /**
     * 删除角色互斥关系。
     */
    public void unbindExclusion(Long roleId, Long excludedRoleId,
                                Long operatorId) {
        com.polyauth.service.ddd.domain.model.RoleExclusion exclusion =
                roleExclusionRepository.findPair(roleId, excludedRoleId)
                        .orElseThrow(() -> new UseCaseException(
                                ApplicationErrorCode.RESOURCE_NOT_FOUND,
                                "角色互斥关系不存在"));
        roleExclusionRepository.delete(exclusion.id());
        auditTrail.recordPermissionChange(operatorId, ADMIN_SYSTEM_CODE,
                "UNBIND_ROLE_EXCLUSION",
                "role:" + exclusion.roleId()
                        + "/exclude:" + exclusion.excludedRoleId(),
                Map.of("roleId", exclusion.roleId(),
                        "excludedRoleId", exclusion.excludedRoleId()), null);
    }

    /**
     * 校验用户-角色关系是否满足基数、互斥与共现约束。
     */
    private void checkRelationConstraints(Long userId, Long roleId) {
        checkRelationConstraints(userId, List.of(roleId));
    }

    /**
     * 校验批量授予后的用户-角色关系是否满足基数、互斥与共现约束。
     */
    private void checkRelationConstraints(Long userId, java.util.Collection<Long> proposedRoleIds) {
        Set<Long> desired = roleGrantRepository.findByUserId(userId).stream()
                .filter(grant -> grant.status().name().equals("ACTIVE"))
                .filter(grant -> grant.isEffective(clock.instant()))
                .map(RoleGrant::roleId)
                .collect(java.util.stream.Collectors.toCollection(HashSet::new));
        desired.addAll(proposedRoleIds);
        List<ConstraintViolation> violations = constraintChecker.check(
                RelationScope.USER_ROLE, userId, desired);
        if (!violations.isEmpty()) {
            throw new UseCaseException(
                    ApplicationErrorCode.RELATION_CONSTRAINT_VIOLATION,
                    formatRoleViolation(violations.get(0)));
        }
    }

    /**
     * 校验角色-权限关系是否满足基数、互斥与共现约束。
     */
    private void checkRolePermissionConstraints(Long roleId, Set<Long> desired) {
        List<ConstraintViolation> violations = constraintChecker.check(
                RelationScope.ROLE_PERMISSION, roleId, desired);
        if (!violations.isEmpty()) {
            throw new UseCaseException(
                    ApplicationErrorCode.RELATION_CONSTRAINT_VIOLATION,
                    ConstraintViolationFormatter.format(violations.get(0),
                            id -> "权限#" + id));
        }
    }

    /**
     * 将用户-角色约束违规中的角色 ID 转换为角色名称。
     */
    private String formatRoleViolation(ConstraintViolation violation) {
        Map<Long, String> names = new LinkedHashMap<>();
        for (Long roleId : violation.relatedItemIds()) {
            roleRepository.findById(roleId)
                    .ifPresent(role -> names.put(roleId, role.roleName()));
        }
        return ConstraintViolationFormatter.format(violation,
                id -> "角色「" + names.getOrDefault(id, "#" + id) + "」");
    }

    /**
     * 校验角色。
     */
    private Role requireRole(Long roleId) {
        if (roleId == null) {
            throw new UseCaseException(ApplicationErrorCode.PARAM_INVALID, "角色 ID 不能为空");
        }
        return roleRepository.findById(roleId)
                .orElseThrow(() -> new UseCaseException(
                        ApplicationErrorCode.RESOURCE_NOT_FOUND, "角色不存在: " + roleId));
    }

    /**
     * 封装 ensureNoExclusion 对应的辅助计算、转换或状态操作。
     */
    private void ensureNoExclusion(Long userId, Long roleId) {
        ensureNoExclusions(userId, Set.of(roleId));
    }

    /**
     * 批量授予时校验待授予角色与已有有效角色、以及待授予集合内部是否互斥。
     */
    private void ensureNoExclusions(Long userId, Set<Long> proposedRoleIds) {
        Set<Long> resulting = roleGrantRepository.findByUserId(userId).stream()
                .filter(grant -> grant.status().name().equals("ACTIVE"))
                .filter(grant -> grant.isEffective(clock.instant()))
                .map(RoleGrant::roleId)
                .collect(java.util.stream.Collectors.toCollection(HashSet::new));
        resulting.addAll(proposedRoleIds);
        for (Long roleId : proposedRoleIds) {
            boolean conflict = roleExclusionRepository.findByRole(roleId).stream()
                    .map(item -> item.peerOf(roleId))
                    .anyMatch(resulting::contains);
            if (conflict) {
                throw new UseCaseException(
                        ApplicationErrorCode.ROLE_EXCLUSION_CONFLICT,
                        "角色与已授予角色互斥");
            }
        }
    }

    /**
     * 校验上级角色。
     */
    private void validateParentRoles(List<Long> parentIds) {
        if (parentIds == null) {
            return;
        }
        for (Long parentId : parentIds) {
            if (parentId == null) {
                continue;
            }
            Role parent = roleRepository.findById(parentId)
                    .orElseThrow(() -> new UseCaseException(
                            ApplicationErrorCode.RESOURCE_NOT_FOUND, "父角色不存在: " + parentId));
            if (!parent.isActive()) {
                throw new UseCaseException(
                        ApplicationErrorCode.PARAM_INVALID, "父角色已停用: " + parentId);
            }
        }
    }

    /**
     * 解析角色类型。
     */
    private RoleType parseRoleType(String value) {
        try {
            return RoleType.valueOf(requireText(value, "角色类型不能为空"));
        } catch (IllegalArgumentException exception) {
            throw new UseCaseException(
                    ApplicationErrorCode.PARAM_INVALID, "角色类型必须为 FUNC");
        }
    }

    /**
     * 解析状态。
     */
    private RoleStatus parseStatus(String value) {
        if (value == null) {
            return null;
        }
        try {
            return RoleStatus.valueOf(value);
        } catch (IllegalArgumentException exception) {
            throw new UseCaseException(
                    ApplicationErrorCode.PARAM_INVALID, "角色状态必须为 ACTIVE 或 DISABLED");
        }
    }

    /**
     * 解析操作操作。
     */
    private OperationAction parseOperationAction(String value) {
        try {
            return OperationAction.valueOf(requireText(value, "授权操作不能为空"));
        } catch (IllegalArgumentException exception) {
            throw new UseCaseException(
                    ApplicationErrorCode.PARAM_INVALID, "未知权限操作: " + value);
        }
    }

    /**
     * 校验目标前提，不满足时抛出业务错误。
     */
    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new UseCaseException(ApplicationErrorCode.PARAM_INVALID, message);
        }
        return value.trim();
    }

    /**
     * 封装 now 对应的辅助计算、转换或状态操作。
     */
    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), clock.getZone());
    }
}
