/* 文件说明：DomainTime 属于基础设施实现，负责DomainTime相关能力并隔离外部技术细节。 */

package com.polyauth.infrastructure.persistence.ddd.mapper;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * 领域瞬时时间与数据库本地时间之间的显式转换。
 */
public final class DomainTime {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    /**
     * 创建 DomainTime 实例并完成对象初始化。
     */
    private DomainTime() {
    }

    /**
     * 将数据库业务时间转换为领域瞬时时间。
     */
    public static Instant toInstant(LocalDateTime value) {
        return value == null ? null : value.atZone(BUSINESS_ZONE).toInstant();
    }

    /**
     * 将领域瞬时时间转换为数据库业务时间。
     */
    public static LocalDateTime toLocalDateTime(Instant value) {
        return value == null ? null : LocalDateTime.ofInstant(value, BUSINESS_ZONE);
    }
}
