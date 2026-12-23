/* 文件说明：IamRole 属于基础设施实现，负责IamRole相关能力并隔离外部技术细节。 */

package com.polyauth.infrastructure.persistence.structured.entity;

import com.polyauth.service.port.role.RoleData;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 角色实体（iam_role）。
 *
 * <p>支持功能角色与岗位型数据角色。parent_id 表示角色继承，子角色继承父角色权限。
 */
@Data
@Entity
@Table(name = "iam_role")
public class IamRole implements RoleData {

    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_DISABLED = "DISABLED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "role_code", nullable = false, length = 64)
    private String roleCode;

    @Column(name = "role_name", nullable = false, length = 128)
    private String roleName;

    /** 固定为 FUNC=功能角色 */
    @Column(name = "role_type", nullable = false, length = 16)
    private String roleType;

    /** 父角色（继承），根为 NULL */
    @Column(name = "parent_id")
    private Long parentId;

    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "is_deleted", nullable = false, columnDefinition = "tinyint")
    private Integer isDeleted;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /** 乐观锁版本号 */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "updated_by")
    private Long updatedBy;
}
