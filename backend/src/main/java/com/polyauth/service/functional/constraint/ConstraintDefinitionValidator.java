/* 文件说明：ConstraintDefinitionValidator 负责ConstraintDefinitionValidator相关职责。 */

package com.polyauth.service.functional.constraint;

import java.util.List;

/**
 * 约束定义的纯函数校验。
 *
 * <p>返回空表示合法；否则返回面向用户的中文原因。两种后端共用同一套规则。
 */
public final class ConstraintDefinitionValidator {

    /**
     * 创建 ConstraintDefinitionValidator 实例并完成对象初始化。
     */
    private ConstraintDefinitionValidator() {
    }

    /**
     * 校验输入或业务条件并返回校验结果。
     */
    public static String validate(ConstraintType type, RelationScope scope,
                                  List<Long> itemIds, Integer minCount, Integer maxCount) {
        if (type == null) {
            return "约束类型不能为空";
        }
        if (scope == null) {
            return "关系域不能为空";
        }
        if (minCount != null && minCount < 0) {
            return "基数下限不能为负数";
        }
        if (maxCount != null && maxCount < 0) {
            return "基数上限不能为负数";
        }
        if (minCount != null && maxCount != null && minCount > maxCount) {
            return "基数下限不能大于上限";
        }
        if (type == ConstraintType.CARDINALITY) {
            if (minCount == null && maxCount == null) {
                return "基数约束至少需要设置下限或上限";
            }
            if (itemIds != null && !itemIds.isEmpty()) {
                return "基数约束不接收成员列表";
            }
            return null;
        }
        if (itemIds == null || itemIds.size() < 2) {
            return "互斥或共现约束至少需要两个成员";
        }
        if (minCount != null || maxCount != null) {
            return "互斥或共现约束不接收基数上下限";
        }
        if (itemIds.stream().distinct().count() != itemIds.size()) {
            return "约束成员不能重复";
        }
        return null;
    }
}
