/* 文件说明：封装 IdentityProfile 用例向调用方返回的业务结果。 */

package com.polyauth.service.ddd.application.result;

import java.util.List;

/**
 * 统一身份当前用户快照。
 */
public record IdentityProfile(
        String subject,
        List<String> roles,
        List<String> permissions,
        String name,
        String no) {
}
