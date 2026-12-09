package com.polyauth.service.ddd.domain.repository;

import com.polyauth.service.ddd.domain.model.UserAccount;
import com.polyauth.service.ddd.domain.model.DomainPage;

import java.util.List;
import java.util.Optional;

/**
 * 用户账号聚合仓储端口。
 */
public interface UserAccountRepository {

    Optional<UserAccount> findById(Long userId);

    Optional<UserAccount> findByUserNo(String userNo);

    DomainPage<UserAccount> findPage(int page, int pageSize, Long orgId,
                                     String accountStatus);

    /**
     * 按组织与账号状态查询全部未删除用户，用于按解密姓名或账号执行关键字检索。
     */
    default List<UserAccount> findAllActive(Long orgId, String accountStatus) {
        return findPage(1, Integer.MAX_VALUE, orgId, accountStatus).items();
    }

    List<UserAccount> findByOrgId(Long orgId);

    UserAccount save(UserAccount user);
}
