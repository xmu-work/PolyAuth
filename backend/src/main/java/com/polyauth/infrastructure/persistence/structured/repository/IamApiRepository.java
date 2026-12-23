/* 文件说明：IamApi持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.structured.repository;

import com.polyauth.infrastructure.persistence.structured.entity.IamApi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 后端 API 目录的 Spring Data JPA 仓储。
 *
 * <p>负责按“请求路径模板 + HTTP 方法”定位 {@code iam_api} 记录，
 * 供鉴权拦截器取得接口所映射的前端权限；同时支持按系统和 API 编码查询管理数据。
 */
@Repository
public interface IamApiRepository extends JpaRepository<IamApi, Long> {
    /**
     * 执行 findByApiPathAndHttpMethod 对应的辅助处理，并保持所在模块的状态一致。
     */
    Optional<IamApi> findByApiPathAndHttpMethod(String apiPath, String httpMethod);
    /**
     * 查找符合条件的业务对象。
     */
    Optional<IamApi> findBySystemIdAndApiCode(Long systemId, String apiCode);
    /**
     * 查找符合条件的业务对象。
     */
    List<IamApi> findBySystemIdAndIsDeleted(Long systemId, Integer isDeleted);
    /**
     * 查找符合条件的业务对象。
     */
    List<IamApi> findByPermissionId(Long permissionId);
}
