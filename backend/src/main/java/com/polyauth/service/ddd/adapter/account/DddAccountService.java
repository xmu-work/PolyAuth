/* 文件说明：DddAccountService 将业务端口适配到对应实现，并完成边界数据转换。 */

package com.polyauth.service.ddd.adapter.account;

import com.polyauth.infrastructure.crypto.CryptoComponent;
import com.polyauth.infrastructure.persistence.structured.entity.IamUser;
import com.polyauth.service.ddd.application.usecase.AccountManagementUseCase;
import com.polyauth.service.ddd.domain.model.DomainPage;
import com.polyauth.service.ddd.domain.model.UserAccount;
import com.polyauth.service.port.account.AccountUseCase;
import com.polyauth.service.port.account.UserAccountData;
import com.polyauth.service.port.account.SensitiveUserView;
import com.polyauth.service.port.account.UserView;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/**
 * 用户账号用例的 DDD 实现适配器。
 */
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.backend-strategy", havingValue = "ddd")
public class DddAccountService implements AccountUseCase {

    private final AccountManagementUseCase useCase;
    private final CryptoComponent crypto;

    /**
     * 创建用户。
     */
    @Override
    public IamUser createUser(String userNo, String password, String realName, String phone,
                              Long orgId, String post) {
        return toEntity(useCase.create(userNo, password, realName, phone, orgId, post, null));
    }

    /**
     * 查询用户。
     */
    @Override
    public Page<IamUser> listUsers(Pageable pageable, Long orgId, String accountStatus) {
        return listUsers(pageable, orgId, accountStatus, null);
    }

    /**
     * 查询用户。
     */
    @Override
    public Page<IamUser> listUsers(Pageable pageable, Long orgId, String accountStatus, String keyword) {
        DomainPage<UserAccount> page = useCase.page(
                pageable.getPageNumber() + 1, pageable.getPageSize(), orgId, accountStatus, keyword);
        return new PageImpl<>(
                page.items().stream().map(this::toEntity).toList(),
                pageable, page.total());
    }

    /**
     * 获取用户。
     */
    @Override
    public IamUser getUser(Long userId) {
        return toEntity(useCase.get(userId));
    }

    /**
     * 修改状态。
     */
    @Override
    public IamUser changeStatus(Long userId, String targetStatus, String reason) {
        return changeStatus(userId, targetStatus, reason, null);
    }

    /**
     * 修改状态。
     */
    @Override
    public IamUser changeStatus(Long userId, String targetStatus, String reason, Long operatorId) {
        return toEntity(useCase.changeStatus(userId, targetStatus, reason, operatorId));
    }

    /**
     * 转移用户。
     */
    @Override
    public IamUser transferUser(Long userId, Long orgId, String post, Long operatorId) {
        return toEntity(useCase.transfer(userId, orgId, post, operatorId));
    }

    /**
     * 转换为视图。
     */
    @Override
    public UserView toView(UserAccountData user) {
        UserView view = new UserView();
        view.setId(user.getId());
        view.setUserNo(user.getUserNo());
        view.setRealName(crypto.maskName(crypto.decrypt(user.getNameEnc())));
        view.setPhoneMasked(user.getPhoneEnc() == null
                ? null : crypto.maskPhone(crypto.decrypt(user.getPhoneEnc())));
        view.setOrgId(user.getOrgId());
        view.setPost(user.getPost());
        view.setAccountStatus(user.getAccountStatus());
        view.setLeaveTime(user.getLeaveTime());
        view.setLastLoginAt(user.getLastLoginAt());
        view.setIsDeleted(user.getIsDeleted());
        view.setCreatedAt(user.getCreatedAt());
        view.setUpdatedAt(user.getUpdatedAt());
        return view;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    @Override
    public SensitiveUserView getSensitiveView(Long userId) {
        com.polyauth.api.admin.vo.SensitiveUserVO sensitive = useCase.sensitive(userId);
        SensitiveUserView view = new SensitiveUserView();
        view.setId(sensitive.getId());
        view.setUserNo(sensitive.getUserNo());
        view.setRealName(sensitive.getRealName());
        view.setPhone(sensitive.getPhone());
        return view;
    }

    /**
     * 转换为entity。
     */
    private IamUser toEntity(UserAccount user) {
        IamUser entity = new IamUser();
        entity.setId(user.id());
        entity.setUserNo(user.userNo());
        entity.setPasswordHash(user.passwordHash());
        entity.setNameEnc(user.nameEnc());
        entity.setNameHash(user.nameHash());
        entity.setPhoneEnc(user.phoneEnc());
        entity.setPhoneHash(user.phoneHash());
        entity.setOrgId(user.orgId());
        entity.setPost(user.post());
        entity.setAccountStatus(user.status().name());
        entity.setLeaveTime(user.leaveTime());
        entity.setLastLoginAt(user.lastLoginAt());
        entity.setIsDeleted(user.deleted() ? 1 : 0);
        entity.setCreatedAt(user.createdAt());
        entity.setUpdatedAt(user.updatedAt());
        entity.setVersion(user.version());
        entity.setCreatedBy(user.createdBy());
        entity.setUpdatedBy(user.updatedBy());
        return entity;
    }
}
