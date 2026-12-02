package com.polyauth.service.port.api;

import java.util.List;
import java.util.Optional;

/**
 * 后端 API 目录用例契约。
 */
public interface ApiUseCase {

    ApiData registerApi(Long systemId, String apiCode, String apiName,
                        String apiPath, String httpMethod);

    List<? extends ApiData> listApis(Long systemId);

    Optional<? extends ApiData> findByRequest(String apiPath, String httpMethod);

    ApiData getApi(Long apiId);
}
