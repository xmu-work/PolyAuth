package com.polyauth.service.functional.constraint;

import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 约束违规信息可读化：将规则产生的目标 ID 映射为角色/权限名称。
 */
public final class ConstraintViolationFormatter {

    private ConstraintViolationFormatter() {
    }

    /**
     * 按约束类型生成带目标名称的提示文案。
     *
     * @param violation 求值结果
     * @param labelResolver 目标 ID 到可读标签的映射（如“角色「教师」”）
     */
    public static String format(ConstraintViolation violation,
                                Function<Long, String> labelResolver) {
        if (violation.relatedItemIds().isEmpty()) {
            return violation.message();
        }
        String labels = violation.relatedItemIds().stream()
                .sorted()
                .map(labelResolver)
                .collect(Collectors.joining("、"));
        if (violation.type() == ConstraintType.COEXISTENCE) {
            return "共现约束冲突：需要同时持有" + labels
                    + "，请补上前置角色，或收回依赖该前置条件的角色";
        }
        if (violation.type() == ConstraintType.MUTEX) {
            return "互斥约束冲突：不能同时持有" + labels + "，请去掉其中一个冲突角色";
        }
        return violation.message();
    }
}
