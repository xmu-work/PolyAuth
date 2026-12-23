/* 文件说明：RoleGrantMapper 属于基础设施实现，负责RoleGrantMapper相关能力并隔离外部技术细节。 */

package com.polyauth.infrastructure.persistence.ddd.mapper;

import com.polyauth.service.ddd.domain.model.RoleGrant;
import com.polyauth.service.ddd.domain.model.RoleGrantStatus;
import com.polyauth.infrastructure.persistence.ddd.entity.RoleGrantEntity;

/**
 * 用户角色授权领域对象与数据库模型映射器。
 */
public final class RoleGrantMapper {

    /**
     * 创建 RoleGrantMapper 实例并完成对象初始化。
     */
    private RoleGrantMapper() {
    }

    /**
     * 将授权数据库模型转换为领域聚合。
     */
    public static RoleGrant toDomain(RoleGrantEntity entity) {
        return RoleGrant.restore(entity.getId(), entity.getUserId(), entity.getRoleId(),
                DomainTime.toInstant(entity.getEffectiveTime()),
                DomainTime.toInstant(entity.getExpireTime()), entity.getGrantBy(),
                entity.getGrantReason(), DomainTime.toInstant(entity.getCreatedAt()),
                DomainTime.toInstant(entity.getUpdatedAt()),
                DomainTime.toInstant(entity.getRevokedAt()),
                RoleGrantStatus.valueOf(entity.getStatus()),
                entity.getVersion());
    }

    /**
     * 将授权领域聚合转换为数据库模型。
     */
    public static RoleGrantEntity toEntity(RoleGrant grant) {
        RoleGrantEntity entity = new RoleGrantEntity();
        entity.setId(grant.id());
        entity.setUserId(grant.userId());
        entity.setRoleId(grant.roleId());
        entity.setEffectiveTime(DomainTime.toLocalDateTime(grant.effectiveTime()));
        entity.setExpireTime(DomainTime.toLocalDateTime(grant.expireTime()));
        entity.setGrantBy(grant.grantBy());
        entity.setGrantReason(grant.reason());
        entity.setStatus(grant.status().name());
        entity.setCreatedAt(DomainTime.toLocalDateTime(grant.createdAt()));
        entity.setUpdatedAt(DomainTime.toLocalDateTime(grant.updatedAt()));
        entity.setRevokedAt(DomainTime.toLocalDateTime(grant.revokedAt()));
        entity.setVersion(grant.version());
        return entity;
    }
}
