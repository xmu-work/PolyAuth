/* 文件说明：接口业务服务，实现对应模块的结构化业务规则与事务编排。 */

package com.polyauth.service.structured.api;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import com.polyauth.service.port.api.ApiUseCase;

import com.polyauth.service.structured.system.SystemService;
import com.polyauth.service.common.enums.ErrorCode;
import com.polyauth.service.common.exception.BusinessException;
import com.polyauth.infrastructure.persistence.structured.entity.IamApi;
import com.polyauth.infrastructure.persistence.structured.repository.IamApiRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 后端 API 目录能力。只负责 API 元数据和请求匹配，不承载角色授权。
 */
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.backend-strategy", havingValue = "structured", matchIfMissing = true)
public class ApiService implements ApiUseCase {

    private static final String STATUS_ACTIVE = IamApi.STATUS_ACTIVE;

    private final IamApiRepository apiRepository;
    private final SystemService systemService;

    /**
     * 注册接口。
     */
    @Transactional
    public IamApi registerApi(Long systemId, String apiCode, String apiName,
                              String apiPath, String httpMethod) {
        systemService.getSystem(systemId);
        String method = httpMethod == null ? null : httpMethod.toUpperCase();
        if (method == null || method.isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_MISSING, "HTTP 方法不能为空");
        }
        if (apiRepository.findBySystemIdAndApiCode(systemId, apiCode).isPresent()) {
            throw new BusinessException(ErrorCode.RESOURCE_DUPLICATE, "API 编码已存在: " + apiCode);
        }
        if (apiRepository.findByApiPathAndHttpMethod(apiPath, method).isPresent()) {
            throw new BusinessException(ErrorCode.RESOURCE_DUPLICATE,
                    "API 路径与方法已存在: " + method + " " + apiPath);
        }

        LocalDateTime now = LocalDateTime.now();
        IamApi api = new IamApi();
        api.setSystemId(systemId);
        api.setApiCode(apiCode);
        api.setApiName(apiName);
        api.setApiPath(apiPath);
        api.setHttpMethod(method);
        api.setStatus(STATUS_ACTIVE);
        api.setIsDeleted(0);
        api.setCreatedAt(now);
        api.setUpdatedAt(now);
        return apiRepository.save(api);
    }

    /**
     * 查询接口。
     */
    public List<IamApi> listApis(Long systemId) {
        return apiRepository.findBySystemIdAndIsDeleted(systemId, 0);
    }

    /**
     * 查找符合条件的业务对象。
     */
    public Optional<IamApi> findByRequest(String apiPath, String httpMethod) {
        return apiRepository.findByApiPathAndHttpMethod(apiPath, httpMethod.toUpperCase())
                .filter(api -> api.getIsDeleted() == 0 && STATUS_ACTIVE.equals(api.getStatus()));
    }

    /**
     * 获取接口。
     */
    public IamApi getApi(Long apiId) {
        return apiRepository.findById(apiId)
                .filter(api -> api.getIsDeleted() == 0)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND, "API 不存在: " + apiId));
    }
}
