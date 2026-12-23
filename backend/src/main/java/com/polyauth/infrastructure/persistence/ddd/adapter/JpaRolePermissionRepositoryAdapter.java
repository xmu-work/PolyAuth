/* 文件说明：JpaRolePermissionRepositoryAdapter 将业务端口适配到对应实现，并完成边界数据转换。 */

package com.polyauth.infrastructure.persistence.ddd.adapter;

import com.polyauth.service.ddd.domain.model.OperationAction;
import com.polyauth.service.ddd.domain.model.RolePermissionGrant;
import com.polyauth.service.ddd.domain.repository.RolePermissionRepository;
import com.polyauth.infrastructure.crypto.RelationSignatureService;
import com.polyauth.infrastructure.persistence.ddd.entity.RolePermissionEntity;
import com.polyauth.infrastructure.persistence.ddd.repository.RolePermissionJpaRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * 角色权限绑定领域端口的 JPA 适配器。
 */
@Repository
@ConditionalOnProperty(name = "app.backend-strategy", havingValue = "ddd")
public class JpaRolePermissionRepositoryAdapter implements RolePermissionRepository {

    private final RolePermissionJpaRepository repository;
    private final RelationSignatureService signatureService;

    /**
     * 注入角色权限绑定 Spring Data Repository 与签名服务。
     */
    public JpaRolePermissionRepositoryAdapter(RolePermissionJpaRepository repository,
                                              RelationSignatureService signatureService) {
        this.repository = repository;
        this.signatureService = signatureService;
    }

    /**
     * 查找符合条件的业务对象。
     */
    @Override
    public List<RolePermissionGrant> findByRoleId(Long roleId) {
        return repository.findByRoleIdOrderByIdAsc(roleId).stream()
                .map(this::toDomain)
                .toList();
    }

    /**
     * 查找符合条件的业务对象。
     */
    @Override
    public List<RolePermissionGrant> findByRoleIds(Collection<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return List.of();
        }
        return repository.findByRoleIdIn(roleIds).stream()
                .map(this::toDomain)
                .toList();
    }

    /**
     * 绑定并返回处理结果。
     */
    @Override
    public void bind(Long roleId, Long permissionId,
                     OperationAction allowedAction, Long operatorId) {
        if (repository.findByRoleIdAndPermissionId(roleId, permissionId).isPresent()) {
            return;
        }
        RolePermissionEntity entity = new RolePermissionEntity();
        entity.setRoleId(roleId);
        entity.setPermissionId(permissionId);
        entity.setAllowedAction(allowedAction.name());
        entity.setSignature(signatureService.signRolePermission(
                roleId, permissionId, allowedAction.name()));
        entity.setCreatedAt(LocalDateTime.now());
        entity.setCreatedBy(operatorId);
        repository.save(entity);
    }

    /**
     * 解绑并返回处理结果。
     */
    @Override
    public void unbind(Long roleId, Long permissionId) {
        repository.findByRoleIdAndPermissionId(roleId, permissionId)
                .ifPresent(repository::delete);
    }

    /**
     * 转换为domain。
     */
    private RolePermissionGrant toDomain(RolePermissionEntity entity) {
        boolean trusted = signatureService.verifyRolePermission(
                entity.getSignature(), entity.getRoleId(), entity.getPermissionId(),
                entity.getAllowedAction());
        if (!trusted) {
            throw new IllegalStateException("角色-权限关系签名校验失败，数据可能被篡改: "
                    + entity.getId());
        }
        return new RolePermissionGrant(entity.getId(), entity.getRoleId(),
                entity.getPermissionId(),
                OperationAction.valueOf(entity.getAllowedAction()),
                entity.getCreatedAt(), entity.getCreatedBy());
    }
}
