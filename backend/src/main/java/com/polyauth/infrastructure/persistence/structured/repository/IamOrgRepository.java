/* 文件说明：IamOrg持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.structured.repository;

import com.polyauth.infrastructure.persistence.structured.entity.IamOrg;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 组织机构树 {@code iam_org} 的 Spring Data JPA 仓储。
 *
 * <p>用于查询根组织、直接下级、组织类型和祖先路径，服务于组织树维护、
 * 用户归属校验以及统一身份接口中的部门查询。
 */
@Repository
public interface IamOrgRepository extends JpaRepository<IamOrg, Long> {
    /**
     * 执行 findByParentId 对应的辅助处理，并保持所在模块的状态一致。
     */
    List<IamOrg> findByParentId(Long parentId);
    /**
     * 查找符合条件的业务对象。
     */
    List<IamOrg> findByOrgType(String orgType);
    /**
     * 查找符合条件的业务对象。
     */
    List<IamOrg> findByParentIdIsNull();
    /**
     * 查找符合条件的业务对象。
     */
    List<IamOrg> findByAncestorsStartingWith(String prefix);
    /**
     * 查找符合条件的业务对象。
     */
    Optional<IamOrg> findByOrgCode(String orgCode);
}
