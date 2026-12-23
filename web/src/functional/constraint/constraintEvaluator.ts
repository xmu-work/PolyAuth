/* 文件说明：约束评估器函数式模块，封装无副作用的纯计算规则。 */

import type {
  ConstraintType,
  RelationConstraint,
  RelationScope,
} from '@/types/constraint.types'

/**
 * 函数式约束工具：无状态、无副作用，输入输出均为不可变数据。
 */

export const CONSTRAINT_TYPE_LABELS: Record<ConstraintType, string> = {
  CARDINALITY: '基数',
  MUTEX: '互斥',
  COEXISTENCE: '共现',
}

export const RELATION_SCOPE_LABELS: Record<RelationScope, string> = {
  USER_ROLE: '用户-角色',
  ROLE_PERMISSION: '角色-权限',
}

/** 校验约束定义；返回空表示合法。 */
export function validateConstraintDefinition(input: {
  constraintType: ConstraintType
  relationScope: RelationScope
  itemIds: number[]
  minCount?: number
  maxCount?: number
}): string | null {
  const { constraintType, itemIds, minCount, maxCount } = input
  if (minCount != null && minCount < 0) {
    return '基数下限不能为负数'
  }
  if (maxCount != null && maxCount < 0) {
    return '基数上限不能为负数'
  }
  if (minCount != null && maxCount != null && minCount > maxCount) {
    return '基数下限不能大于上限'
  }
  if (constraintType === 'CARDINALITY') {
    if (minCount == null && maxCount == null) {
      return '基数约束至少需要设置下限或上限'
    }
    if (itemIds.length > 0) {
      return '基数约束不接收成员列表'
    }
    return null
  }
  if (itemIds.length < 2) {
    return '互斥或共现约束至少需要两个成员'
  }
  if (new Set(itemIds).size !== itemIds.length) {
    return '约束成员不能重复'
  }
  return null
}

/** 生成约束的人类可读描述。 */
export function describeConstraint(constraint: RelationConstraint): string {
  const typeLabel = CONSTRAINT_TYPE_LABELS[constraint.constraintType]
  const scopeLabel = RELATION_SCOPE_LABELS[constraint.relationScope]
  if (constraint.constraintType === 'CARDINALITY') {
    const min = constraint.minCount ?? 0
    const max = constraint.maxCount ?? '∞'
    return `${scopeLabel} · ${typeLabel}：[${min}, ${max}]`
  }
  return `${scopeLabel} · ${typeLabel}：${constraint.itemIds.join(' / ')}`
}

/** 解析逗号分隔的成员 ID，去重并忽略空项。 */
export function parseItemIds(input: string): number[] {
  return Array.from(
    new Set(
      input
        .split(/[,，\s]+/)
        .map((value) => Number(value.trim()))
        .filter((value) => Number.isInteger(value) && value > 0),
    ),
  )
}
