/* 文件说明：定义权限节点领域模型及其承载的业务规则。 */

package com.polyauth.service.ddd.domain.model;

import com.polyauth.service.ddd.domain.exception.DomainErrorCode;
import com.polyauth.service.ddd.domain.exception.DomainRuleException;

import java.time.LocalDateTime;

/**
 * 前端菜单或按钮权限节点。
 */
public final class PermissionNode {

    private final Long id;
    private final Long systemId;
    private final Long parentId;
    private final String permissionCode;
    private final String permissionName;
    private final String permissionType;
    private final String routePath;
    private final OperationAction action;
    private final Integer sortNo;
    private final String status;
    private final boolean deleted;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    /**
     * 创建 PermissionNode 实例并完成对象初始化。
     */
    private PermissionNode(Long id, Long systemId, Long parentId,
                           String permissionCode, String permissionName,
                           String permissionType, String routePath,
                           OperationAction action, Integer sortNo, String status,
                           boolean deleted, LocalDateTime createdAt,
                           LocalDateTime updatedAt) {
        this.id = id;
        this.systemId = systemId;
        this.parentId = parentId;
        this.permissionCode = permissionCode;
        this.permissionName = permissionName;
        this.permissionType = permissionType;
        this.routePath = routePath;
        this.action = action;
        this.sortNo = sortNo;
        this.status = status;
        this.deleted = deleted;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /**
     * 创建菜单或按钮权限。
     */
    public static PermissionNode create(Long systemId, Long parentId,
                                        String code, String name, String type,
                                        String routePath, OperationAction action,
                                        Integer sortNo, LocalDateTime now) {
        if (systemId == null || code == null || code.isBlank()
                || name == null || name.isBlank()) {
            throw new DomainRuleException(
                    DomainErrorCode.PERMISSION_INVALID, "权限字段不完整");
        }
        if (!"MENU".equals(type) && !"BUTTON".equals(type)) {
            throw new DomainRuleException(
                    DomainErrorCode.PERMISSION_INVALID,
                    "权限类型必须为 MENU 或 BUTTON");
        }
        return new PermissionNode(null, systemId, parentId, code.trim(),
                name.trim(), type, routePath, action,
                sortNo == null ? 0 : sortNo, "ACTIVE", false, now, now);
    }

    /**
     * 从持久化事实恢复权限节点。
     */
    public static PermissionNode restore(Long id, Long systemId, Long parentId,
                                         String code, String name, String type,
                                         String routePath, OperationAction action,
                                         Integer sortNo, String status,
                                         boolean deleted, LocalDateTime createdAt,
                                         LocalDateTime updatedAt) {
        return new PermissionNode(id, systemId, parentId, code, name, type,
                routePath, action, sortNo, status, deleted, createdAt, updatedAt);
    }

    /**
     * 判断有效条件是否成立。
     */
    public boolean isActive() {
        return !deleted && "ACTIVE".equals(status);
    }

    /**
     * 封装与标识相关的辅助处理能力。
     */
    public Long id() {
        return id;
    }

    /**
     * 封装与系统标识相关的辅助处理能力。
     */
    public Long systemId() {
        return systemId;
    }

    /**
     * 封装与上级标识相关的辅助处理能力。
     */
    public Long parentId() {
        return parentId;
    }

    /**
     * 封装与权限编码相关的辅助处理能力。
     */
    public String permissionCode() {
        return permissionCode;
    }

    /**
     * 封装与权限名称相关的辅助处理能力。
     */
    public String permissionName() {
        return permissionName;
    }

    /**
     * 封装与权限类型相关的辅助处理能力。
     */
    public String permissionType() {
        return permissionType;
    }

    /**
     * 封装 routePath 对应的辅助计算、转换或状态操作。
     */
    public String routePath() {
        return routePath;
    }

    /**
     * 封装与操作相关的辅助处理能力。
     */
    public OperationAction action() {
        return action;
    }

    /**
     * 按指定规则排列目标数据。
     */
    public Integer sortNo() {
        return sortNo;
    }

    /**
     * 封装与状态相关的辅助处理能力。
     */
    public String status() {
        return status;
    }

    /**
     * 删除目标对象或解除对应关系。
     */
    public boolean deleted() {
        return deleted;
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
}
