/* 文件说明：ApiUseCase 负责接口相关职责。 */

package com.polyauth.service.port.api;

import java.util.List;
import java.util.Optional;

/**
 * 后端 API 目录用例契约。
 */
public interface ApiUseCase {

    /**
     * 注册接口。
     */
    ApiData registerApi(Long systemId, String apiCode, String apiName,
                        String apiPath, String httpMethod);

    /**
     * 查询接口。
     */
    List<? extends ApiData> listApis(Long systemId);

    /**
     * 查找符合条件的业务对象。
     */
    Optional<? extends ApiData> findByRequest(String apiPath, String httpMethod);

    /**
     * 获取接口。
     */
    ApiData getApi(Long apiId);
}
