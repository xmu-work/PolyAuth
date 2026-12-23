/* 文件说明：定义角色领域模型及其承载的业务规则。 */

package com.polyauth.service.ddd.domain.model;

import com.polyauth.service.ddd.domain.exception.DomainErrorCode;
import com.polyauth.service.ddd.domain.exception.DomainRuleException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 角色聚合根，维护角色状态和多继承关系。
 */
public final class Role {

    private Long id;
    private final String roleCode;
    private String roleName;
    private final RoleType roleType;
    private List<Long> parentIds;
    private RoleStatus status;
    private String description;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long version;
    private Long createdBy;
    private Long updatedBy;

    /**
     * 创建 Role 实例并完成对象初始化。
     */
    private Role(Long id, String roleCode, String roleName, RoleType roleType,
                 List<Long> parentIds, RoleStatus status, String description,
                 LocalDateTime createdAt, LocalDateTime updatedAt,
                 Long version, Long createdBy, Long updatedBy) {
        this.id = id;
        this.roleCode = roleCode;
        this.roleName = roleName;
        this.roleType = roleType;
        this.parentIds = normalizeParentIds(parentIds);
        this.status = status;
        this.description = description;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.version = version;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
    }

    /**
     * 创建一个启用状态的领域角色。
     */
    public static Role create(String roleCode, String roleName, RoleType roleType,
                              String description, List<Long> parentIds, Long operatorId,
                              LocalDateTime now) {
        requireText(roleCode, "角色编码不能为空");
        requireText(roleName, "角色名称不能为空");
        if (roleType == null) {
            throw new DomainRuleException(DomainErrorCode.INVALID_ROLE, "角色类型不能为空");
        }
        return new Role(
                null,
                roleCode.trim(),
                roleName.trim(),
                roleType,
                parentIds,
                RoleStatus.ACTIVE,
                normalize(description),
                now,
                now,
                0L,
                operatorId,
                operatorId);
    }

    /**
     * 创建角色并指定单个父角色（兼容旧调用）。
     */
    public static Role create(String roleCode, String roleName, RoleType roleType,
                              String description, Long parentId, Long operatorId,
                              LocalDateTime now) {
        return create(roleCode, roleName, roleType, description,
                parentId == null ? List.of() : List.of(parentId), operatorId, now);
    }

    /**
     * 从持久化事实恢复角色聚合。
     */
    public static Role restore(Long id, String roleCode, String roleName, RoleType roleType,
                               List<Long> parentIds, RoleStatus status, String description,
                               LocalDateTime createdAt, LocalDateTime updatedAt,
                               Long version, Long createdBy, Long updatedBy) {
        return new Role(id, roleCode, roleName, roleType, parentIds, status, description,
                createdAt, updatedAt, version, createdBy, updatedBy);
    }

    /**
     * 恢复角色并指定单个父角色（兼容旧调用）。
     */
    public static Role restore(Long id, String roleCode, String roleName, RoleType roleType,
                               Long parentId, RoleStatus status, String description,
                               LocalDateTime createdAt, LocalDateTime updatedAt,
                               Long version, Long createdBy, Long updatedBy) {
        return restore(id, roleCode, roleName, roleType,
                parentId == null ? List.of() : List.of(parentId), status, description,
                createdAt, updatedAt, version, createdBy, updatedBy);
    }

    /**
     * 修改角色基础信息并维护非自身继承约束。
     */
    public void update(String roleName, String description, RoleStatus status,
                       List<Long> parentIds, Long operatorId, LocalDateTime now) {
        List<Long> normalized = normalizeParentIds(parentIds);
        if (id != null && normalized.contains(id)) {
            throw new DomainRuleException(
                    DomainErrorCode.ROLE_INHERIT_CYCLE, "角色不能继承自身");
        }
        if (roleName != null) {
            requireText(roleName, "角色名称不能为空");
            this.roleName = roleName.trim();
        }
        if (status != null) {
            this.status = status;
        }
        this.parentIds = normalized;
        this.description = normalize(description);
        this.updatedAt = now;
        this.updatedBy = operatorId;
    }

    /**
     * 修改角色并指定单个父角色（兼容旧调用）。
     */
    public void update(String roleName, String description, RoleStatus status,
                       Long parentId, Long operatorId, LocalDateTime now) {
        update(roleName, description, status,
                parentId == null ? List.of() : List.of(parentId), operatorId, now);
    }

    /**
     * 判断角色是否处于启用状态。
     */
    public boolean isActive() {
        return status == RoleStatus.ACTIVE;
    }

    /**
     * 封装与标识相关的辅助处理能力。
     */
    public Long id() {
        return id;
    }

    /**
     * 封装与角色编码相关的辅助处理能力。
     */
    public String roleCode() {
        return roleCode;
    }

    /**
     * 封装与角色名称相关的辅助处理能力。
     */
    public String roleName() {
        return roleName;
    }

    /**
     * 封装与角色类型相关的辅助处理能力。
     */
    public RoleType roleType() {
        return roleType;
    }

    /**
     * 首个父角色，兼容仍按单父读取的调用方。
     */
    public Long parentId() {
        return parentIds.isEmpty() ? null : parentIds.get(0);
    }

    /**
     * 全部父角色。
     */
    public List<Long> parentIds() {
        return parentIds;
    }

    /**
     * 封装与状态相关的辅助处理能力。
     */
    public RoleStatus status() {
        return status;
    }

    /**
     * 封装 description 对应的辅助计算、转换或状态操作。
     */
    public String description() {
        return description;
    }

    /**
     * 创建新的业务对象并返回创建结果。
     */
    public LocalDateTime createdAt() {
        return createdAt;
    }

    /**
     * 修改目标对象并返回更新后的结果。
     */
    public LocalDateTime updatedAt() {
        return updatedAt;
    }

    /**
     * 封装 version 对应的辅助计算、转换或状态操作。
     */
    public Long version() {
        return version;
    }

    /**
     * 创建新的业务对象并返回创建结果。
     */
    public Long createdBy() {
        return createdBy;
    }

    /**
     * 修改目标对象并返回更新后的结果。
     */
    public Long updatedBy() {
        return updatedBy;
    }

    /**
     * 规范化上级标识。
     */
    private static List<Long> normalizeParentIds(List<Long> values) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }
        return values.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    /**
     * 校验目标前提，不满足时抛出业务错误。
     */
    private static void requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new DomainRuleException(DomainErrorCode.INVALID_ROLE, message);
        }
    }

    /**
     * 规范化输入数据并返回统一形式。
     */
    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
