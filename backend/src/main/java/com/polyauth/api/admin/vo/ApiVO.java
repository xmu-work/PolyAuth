/* 文件说明：ApiVO 接口数据模型，用于在 HTTP 边界传递接口相关字段。 */

package com.polyauth.api.admin.vo;

import com.polyauth.service.port.api.ApiData;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 后端 API 目录响应视图。
 */
@Data
public class ApiVO {

    private Long id;
    private Long systemId;
    private Long permissionId;
    private String apiCode;
    private String apiName;
    private String apiPath;
    private String httpMethod;
    private String status;
    private Integer isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * 将端口 API 模型转换为 VO。
     */
    public static ApiVO from(ApiData api) {
        ApiVO vo = new ApiVO();
        vo.setId(api.getId());
        vo.setSystemId(api.getSystemId());
        vo.setPermissionId(api.getPermissionId());
        vo.setApiCode(api.getApiCode());
        vo.setApiName(api.getApiName());
        vo.setApiPath(api.getApiPath());
        vo.setHttpMethod(api.getHttpMethod());
        vo.setStatus(api.getStatus());
        vo.setIsDeleted(api.getIsDeleted());
        vo.setCreatedAt(api.getCreatedAt());
        vo.setUpdatedAt(api.getUpdatedAt());
        return vo;
    }
}
