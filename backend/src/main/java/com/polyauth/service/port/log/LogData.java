package com.polyauth.service.port.log;

import java.time.LocalDateTime;

/**
 * 统一日志用例的共享返回模型。
 */
public interface LogData {

    Long getLogId();

    String getLogType();

    Long getUserId();

    String getUsername();

    String getAction();

    LocalDateTime getOperateTime();

    Integer getSuccess();

    String getTarget();

    String getIp();

    String getSystemCode();

    String getDetail();

    String getBeforeSnapshot();

    String getAfterSnapshot();

    String getDecisionId();

    String getRequestId();
}
