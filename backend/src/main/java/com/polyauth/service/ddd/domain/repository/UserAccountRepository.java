/* 文件说明：声明 UserAccountRepository 领域仓储端口，为业务层提供领域对象存取能力。 */

package com.polyauth.service.ddd.domain.repository;

import com.polyauth.service.ddd.domain.model.UserAccount;
import com.polyauth.service.ddd.domain.model.DomainPage;

import java.util.List;
import java.util.Optional;

/**
 * 用户账号聚合仓储端口。
 */
public interface UserAccountRepository {

    /**
     * 查找符合条件的业务对象。
     */
    Optional<UserAccount> findById(Long userId);

    /**
     * 查找符合条件的业务对象。
     */
    Optional<UserAccount> findByUserNo(String userNo);

    /**
     * 查找页面。
     */
    DomainPage<UserAccount> findPage(int page, int pageSize, Long orgId,
                                     String accountStatus);

    /**
     * 按组织与账号状态查询全部未删除用户，用于按解密姓名或账号执行关键字检索。
     */
    default List<UserAccount> findAllActive(Long orgId, String accountStatus) {
        return findPage(1, Integer.MAX_VALUE, orgId, accountStatus).items();
    }

    /**
     * 查找符合条件的业务对象。
     */
    List<UserAccount> findByOrgId(Long orgId);

    /**
     * 保存目标数据并返回持久化结果。
     */
    UserAccount save(UserAccount user);
}
