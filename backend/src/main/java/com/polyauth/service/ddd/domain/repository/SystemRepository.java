/* 文件说明：声明 SystemRepository 领域仓储端口，为业务层提供领域对象存取能力。 */

package com.polyauth.service.ddd.domain.repository;

import com.polyauth.service.ddd.domain.model.BusinessSystem;

import java.util.List;
import java.util.Optional;

/**
 * 业务系统聚合仓储端口。
 */
public interface SystemRepository {

    /**
     * 查找符合条件的业务对象。
     */
    Optional<BusinessSystem> findById(Long systemId);

    /**
     * 查找符合条件的业务对象。
     */
    Optional<BusinessSystem> findByCode(String code);

    /**
     * 查找全部。
     */
    List<BusinessSystem> findAll();

    /**
     * 保存目标数据并返回持久化结果。
     */
    BusinessSystem save(BusinessSystem system);
}
