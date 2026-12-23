/* 文件说明：Result 负责相关职责。 */

package com.polyauth.api.shared;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.polyauth.service.common.enums.ErrorCode;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 统一响应包。
 *
 * <p>对应 API 设计说明书 1.3 统一响应包：
 * <pre>
 * { "code": 0, "message": "success", "data": {}, "request_id": "...", "timestamp": "..." }
 * </pre>
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Result<T> {

    /** 业务码，0 表示成功 */
    private int code;

    /** 人类可读信息 */
    private String message;

    /** 业务数据 */
    private T data;

    /** 请求追踪 ID */
    private String requestId;

    /** 服务端时间 */
    private LocalDateTime timestamp;

    /**
     * 创建 Result 实例并完成对象初始化。
     */
    private Result() {
    }

    /**
     * 封装 success 对应的辅助计算、转换或状态操作。
     */
    public static <T> Result<T> success(T data) {
        Result<T> r = new Result<>();
        r.code = ErrorCode.SUCCESS.getCode();
        r.message = ErrorCode.SUCCESS.getMessage();
        r.data = data;
        r.timestamp = LocalDateTime.now();
        return r;
    }

    /**
     * 封装 success 对应的辅助计算、转换或状态操作。
     */
    public static <T> Result<T> success() {
        return success(null);
    }

    /**
     * 封装 fail 对应的辅助计算、转换或状态操作。
     */
    public static <T> Result<T> fail(ErrorCode errorCode) {
        Result<T> r = new Result<>();
        r.code = errorCode.getCode();
        r.message = errorCode.getMessage();
        r.timestamp = LocalDateTime.now();
        return r;
    }

    /**
     * 封装 fail 对应的辅助计算、转换或状态操作。
     */
    public static <T> Result<T> fail(ErrorCode errorCode, String message) {
        Result<T> r = new Result<>();
        r.code = errorCode.getCode();
        r.message = message;
        r.timestamp = LocalDateTime.now();
        return r;
    }

    /**
     * 封装 fail 对应的辅助计算、转换或状态操作。
     */
    public static <T> Result<T> fail(int code, String message) {
        Result<T> r = new Result<>();
        r.code = code;
        r.message = message;
        r.timestamp = LocalDateTime.now();
        return r;
    }
}
