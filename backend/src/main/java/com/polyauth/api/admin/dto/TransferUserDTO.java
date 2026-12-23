/* 文件说明：TransferUserDTO 接口数据模型，用于在 HTTP 边界传递转移用户相关字段。 */

package com.polyauth.api.admin.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 用户调岗请求。
 */
@Data
public class TransferUserDTO {

    @NotNull
    @Positive
    private Long orgId;

    @Size(max = 64)
    private String post;
}
