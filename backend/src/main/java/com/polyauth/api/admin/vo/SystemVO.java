/* 文件说明：SystemVO 接口数据模型，用于在 HTTP 边界传递系统相关字段。 */

package com.polyauth.api.admin.vo;

import com.polyauth.service.port.system.SystemData;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 接入系统安全视图，不暴露接入方密钥和内部公钥字段。
 */
@Data
public class SystemVO {

    private Long id;
    private String systemCode;
    private String systemName;
    private String callbackUrl;
    private String status;
    private String description;
    private Integer isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * 将端口系统模型转换为安全视图。
     */
    public static SystemVO from(SystemData system) {
        SystemVO vo = new SystemVO();
        vo.setId(system.getId());
        vo.setSystemCode(system.getSystemCode());
        vo.setSystemName(system.getSystemName());
        vo.setCallbackUrl(system.getCallbackUrl());
        vo.setStatus(system.getStatus());
        vo.setDescription(system.getDescription());
        vo.setIsDeleted(system.getIsDeleted());
        vo.setCreatedAt(system.getCreatedAt());
        vo.setUpdatedAt(system.getUpdatedAt());
        return vo;
    }
}
