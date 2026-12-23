/* 文件说明：ConstraintType 负责约束类型相关职责。 */

package com.polyauth.service.functional.constraint;

/**
 * RBAC2 关系约束类型。
 *
 * <p>函数式约束核心只认识约束的数学形态，不依赖任何持久化或框架类型。
 */
public enum ConstraintType {

    /** 基数约束：关系基数的上下限。 */
    CARDINALITY,

    /** 互斥约束：同一主体不能同时持有集合中的两个及以上目标。 */
    MUTEX,

    /** 共现约束：同一主体持有集合中任一目标时，必须同时持有集合中的全部目标。 */
    COEXISTENCE
}
