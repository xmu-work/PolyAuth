/* 文件说明：JpaUserAccountRepositoryAdapter 将业务端口适配到对应实现，并完成边界数据转换。 */

package com.polyauth.infrastructure.persistence.ddd.adapter;

import com.polyauth.service.ddd.domain.model.UserAccount;
import com.polyauth.service.ddd.domain.model.DomainPage;
import com.polyauth.service.ddd.domain.repository.UserAccountRepository;
import com.polyauth.infrastructure.crypto.RelationSignatureService;
import com.polyauth.infrastructure.persistence.ddd.entity.UserAccountEntity;
import com.polyauth.infrastructure.persistence.ddd.mapper.UserAccountMapper;
import com.polyauth.infrastructure.persistence.ddd.repository.UserAccountJpaRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

/**
 * 用户账号领域端口的只读关系数据库适配器。
 */
@Repository
@ConditionalOnProperty(name = "app.backend-strategy", havingValue = "ddd")
public class JpaUserAccountRepositoryAdapter implements UserAccountRepository {

    private final UserAccountJpaRepository repository;
    private final RelationSignatureService signatureService;

    /**
     * 注入账号 Spring Data Repository 与签名服务。
     */
    public JpaUserAccountRepositoryAdapter(UserAccountJpaRepository repository,
                                           RelationSignatureService signatureService) {
        this.repository = repository;
        this.signatureService = signatureService;
    }

    /**
     * 查找符合条件的业务对象。
     */
    @Override
    public Optional<UserAccount> findById(Long userId) {
        return repository.findById(userId).map(this::toDomainVerified);
    }

    /**
     * 查找符合条件的业务对象。
     */
    @Override
    public Optional<UserAccount> findByUserNo(String userNo) {
        return repository.findByUserNoAndIsDeleted(userNo, 0).map(this::toDomainVerified);
    }

    /**
     * 保存目标数据并返回持久化结果。
     */
    @Override
    public UserAccount save(UserAccount user) {
        UserAccountEntity entity = repository.save(UserAccountMapper.toEntity(user));
        // 新建用户时主键在首次 save 后生成，签名需基于最终 id 计算。
        entity.setSignature(signatureService.signUser(
                entity.getId(), entity.getUserNo(), entity.getNameEnc(),
                entity.getPhoneEnc(), entity.getOrgId(), entity.getPost(),
                entity.getAccountStatus(), entity.getIsDeleted()));
        return toDomainVerified(repository.save(entity));
    }

    /**
     * 查找页面。
     */
    @Override
    public DomainPage<UserAccount> findPage(int page, int pageSize, Long orgId,
                                            String accountStatus) {
        Page<UserAccountEntity> result = repository.findPage(
                orgId, accountStatus, PageRequest.of(page - 1, pageSize));
        return new DomainPage<>(result.getTotalElements(), page, pageSize,
                result.getContent().stream()
                        .map(this::toDomainVerified)
                        .toList());
    }

    /**
     * 查找全部有效。
     */
    @Override
    public List<UserAccount> findAllActive(Long orgId, String accountStatus) {
        return repository.findAllActive(orgId, accountStatus).stream()
                .map(this::toDomainVerified)
                .toList();
    }

    /**
     * 查找符合条件的业务对象。
     */
    @Override
    public List<UserAccount> findByOrgId(Long orgId) {
        return repository.findByOrgIdAndIsDeleted(orgId, 0).stream()
                .map(this::toDomainVerified)
                .toList();
    }

    /**
     * 转换为domainverified。
     */
    private UserAccount toDomainVerified(UserAccountEntity entity) {
        boolean trusted = signatureService.verifyUser(
                entity.getSignature(), entity.getId(), entity.getUserNo(),
                entity.getNameEnc(), entity.getPhoneEnc(), entity.getOrgId(),
                entity.getPost(), entity.getAccountStatus(), entity.getIsDeleted());
        if (!trusted) {
            throw new IllegalStateException("用户信息签名校验失败，数据可能被篡改: "
                    + entity.getId());
        }
        return UserAccountMapper.toDomain(entity);
    }
}
