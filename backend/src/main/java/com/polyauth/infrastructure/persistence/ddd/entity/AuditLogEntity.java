/* 文件说明：审计日志持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.ddd.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * 只追加统一审计日志数据库模型。
 */
@Entity
@Table(name = "iam_log")
public class AuditLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "log_id")
    private Long logId;

    @Column(name = "log_type", nullable = false, length = 32)
    private String logType;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "username", length = 128)
    private String username;

    @Column(name = "action", nullable = false, length = 128)
    private String action;

    @Column(name = "operate_time", nullable = false)
    private LocalDateTime operateTime;

    @Column(name = "success", nullable = false)
    private Integer success;

    @Column(name = "target", length = 255)
    private String target;

    @Column(name = "ip", length = 64)
    private String ip;

    @Column(name = "system_code", length = 64)
    private String systemCode;

    @Column(name = "detail", columnDefinition = "json")
    private String detail;

    @Column(name = "before_snapshot", columnDefinition = "json")
    private String beforeSnapshot;

    @Column(name = "after_snapshot", columnDefinition = "json")
    private String afterSnapshot;

    @Column(name = "request_id", length = 64)
    private String requestId;

    @Column(name = "decision_id", length = 64)
    private String decisionId;

    /**
     * 获取日志标识。
     */
    public Long getLogId() {
        return logId;
    }

    /**
     * 设置日志标识。
     */
    public void setLogId(Long logId) {
        this.logId = logId;
    }

    /**
     * 获取日志类型。
     */
    public String getLogType() {
        return logType;
    }

    /**
     * 设置日志类型。
     */
    public void setLogType(String logType) {
        this.logType = logType;
    }

    /**
     * 获取用户标识。
     */
    public Long getUserId() {
        return userId;
    }

    /**
     * 设置用户标识。
     */
    public void setUserId(Long userId) {
        this.userId = userId;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public String getUsername() {
        return username;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setUsername(String username) {
        this.username = username;
    }

    /**
     * 获取操作。
     */
    public String getAction() {
        return action;
    }

    /**
     * 设置操作。
     */
    public void setAction(String action) {
        this.action = action;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public LocalDateTime getOperateTime() {
        return operateTime;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setOperateTime(LocalDateTime operateTime) {
        this.operateTime = operateTime;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public Integer getSuccess() {
        return success;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setSuccess(Integer success) {
        this.success = success;
    }

    /**
     * 获取目标。
     */
    public String getTarget() {
        return target;
    }

    /**
     * 设置目标。
     */
    public void setTarget(String target) {
        this.target = target;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public String getIp() {
        return ip;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setIp(String ip) {
        this.ip = ip;
    }

    /**
     * 获取系统编码。
     */
    public String getSystemCode() {
        return systemCode;
    }

    /**
     * 设置系统编码。
     */
    public void setSystemCode(String systemCode) {
        this.systemCode = systemCode;
    }

    /**
     * 获取详情。
     */
    public String getDetail() {
        return detail;
    }

    /**
     * 设置详情。
     */
    public void setDetail(String detail) {
        this.detail = detail;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public String getBeforeSnapshot() {
        return beforeSnapshot;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setBeforeSnapshot(String beforeSnapshot) {
        this.beforeSnapshot = beforeSnapshot;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public String getAfterSnapshot() {
        return afterSnapshot;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setAfterSnapshot(String afterSnapshot) {
        this.afterSnapshot = afterSnapshot;
    }

    /**
     * 获取请求标识。
     */
    public String getRequestId() {
        return requestId;
    }

    /**
     * 设置请求标识。
     */
    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    /**
     * 获取鉴权决策标识。
     */
    public String getDecisionId() {
        return decisionId;
    }

    /**
     * 设置鉴权决策标识。
     */
    public void setDecisionId(String decisionId) {
        this.decisionId = decisionId;
    }
}
