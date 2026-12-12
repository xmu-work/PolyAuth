package com.polyauth.infrastructure.persistence.ddd.adapter;

import com.polyauth.service.ddd.domain.model.RoleGrant;
import com.polyauth.service.ddd.domain.repository.RoleGrantRepository;
import com.polyauth.infrastructure.crypto.RelationSignatureService;
import com.polyauth.infrastructure.persistence.ddd.entity.RoleGrantEntity;
import com.polyauth.infrastructure.persistence.ddd.mapper.RoleGrantMapper;
import com.polyauth.infrastructure.persistence.ddd.repository.RoleGrantJpaRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 用户角色授权领域端口的 JPA 适配器。
 */
@Repository
@ConditionalOnProperty(name = "app.backend-strategy", havingValue = "ddd")
public class JpaRoleGrantRepositoryAdapter implements RoleGrantRepository {

    private final RoleGrantJpaRepository repository;
    private final RelationSignatureService signatureService;

    /**
     * 注入角色授权 Spring Data Repository 与签名服务。
     */
    public JpaRoleGrantRepositoryAdapter(RoleGrantJpaRepository repository,
                                         RelationSignatureService signatureService) {
        this.repository = repository;
        this.signatureService = signatureService;
    }

    @Override
    public Optional<RoleGrant> findByUserIdAndRoleId(Long userId, Long roleId) {
        return repository.findByUserIdAndRoleId(userId, roleId)
                .map(this::toDomainVerified);
    }

    @Override
    public List<RoleGrant> findByUserId(Long userId) {
        return repository.findByUserIdOrderByIdAsc(userId).stream()
                .map(this::toDomainVerified)
                .toList();
    }

    @Override
    public List<RoleGrant> findByRoleId(Long roleId) {
        return repository.findByRoleIdOrderByIdAsc(roleId).stream()
                .map(this::toDomainVerified)
                .toList();
    }

    @Override
    public RoleGrant save(RoleGrant grant) {
        RoleGrantEntity entity = RoleGrantMapper.toEntity(grant);
        entity.setSignature(signatureService.signUserRole(
                entity.getUserId(), entity.getRoleId(), entity.getStatus(),
                entity.getEffectiveTime(), entity.getExpireTime()));
        return toDomainVerified(repository.save(entity));
    }

    private RoleGrant toDomainVerified(RoleGrantEntity entity) {
        boolean trusted = signatureService.verifyUserRole(
                entity.getSignature(), entity.getUserId(), entity.getRoleId(),
                entity.getStatus(), entity.getEffectiveTime(), entity.getExpireTime());
        if (!trusted) {
            throw new IllegalStateException("用户-角色关系签名校验失败，数据可能被篡改: "
                    + entity.getId());
        }
        return RoleGrantMapper.toDomain(entity);
    }
}
