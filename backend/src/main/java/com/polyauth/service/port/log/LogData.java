/* 文件说明：LogData 负责日志相关职责。 */

package com.polyauth.service.port.log;

import java.time.LocalDateTime;

/**
 * 统一日志用例的共享返回模型。
 */
public interface LogData {

    /**
     * 获取日志标识。
     */
    Long getLogId();

    /**
     * 获取日志类型。
     */
    String getLogType();

    /**
     * 获取用户标识。
     */
    Long getUserId();

    /**
     * 获取目标数据并返回给调用方。
     */
    String getUsername();

    /**
     * 获取操作。
     */
    String getAction();

    /**
     * 获取目标数据并返回给调用方。
     */
    LocalDateTime getOperateTime();

    /**
     * 获取目标数据并返回给调用方。
     */
    Integer getSuccess();

    /**
     * 获取目标。
     */
    String getTarget();

    /**
     * 获取目标数据并返回给调用方。
     */
    String getIp();

    /**
     * 获取系统编码。
     */
    String getSystemCode();

    /**
     * 获取详情。
     */
    String getDetail();

    /**
     * 获取目标数据并返回给调用方。
     */
    String getBeforeSnapshot();

    /**
     * 获取目标数据并返回给调用方。
     */
    String getAfterSnapshot();

    /**
     * 获取鉴权决策标识。
     */
    String getDecisionId();

    /**
     * 获取请求标识。
     */
    String getRequestId();
}
