/* 文件说明：自动化测试：验证约束评估器模块的交互、分支和边界行为。 */

import { describe, expect, it } from 'vitest'
import {
  describeConstraint,
  parseItemIds,
  validateConstraintDefinition,
} from '@/functional/constraint/constraintEvaluator'
import { RelationConstraint } from '@/domain/constraint/RelationConstraint'
import type { RelationConstraint as RelationConstraintData } from '@/types/constraint.types'

const cardFact: RelationConstraintData = {
  constraintId: 1,
  constraintType: 'CARDINALITY',
  relationScope: 'USER_ROLE',
  subjectId: null,
  itemIds: [],
  minCount: null,
  maxCount: 8,
  enabled: true,
  description: null,
}

describe('RBAC2 函数式约束工具', () => {
  it('基数约束必须有上下限且不接收成员', () => {
    expect(
      validateConstraintDefinition({
        constraintType: 'CARDINALITY',
        relationScope: 'USER_ROLE',
        itemIds: [],
      }),
    ).toBe('基数约束至少需要设置下限或上限')
    expect(
      validateConstraintDefinition({
        constraintType: 'CARDINALITY',
        relationScope: 'USER_ROLE',
        itemIds: [1, 2],
        maxCount: 8,
      }),
    ).toBe('基数约束不接收成员列表')
    expect(
      validateConstraintDefinition({
        constraintType: 'CARDINALITY',
        relationScope: 'USER_ROLE',
        itemIds: [],
        maxCount: 8,
      }),
    ).toBeNull()
  })

  it('互斥与共现至少需要两个不重复成员', () => {
    expect(
      validateConstraintDefinition({
        constraintType: 'MUTEX',
        relationScope: 'USER_ROLE',
        itemIds: [1],
      }),
    ).toBe('互斥或共现约束至少需要两个成员')
    expect(
      validateConstraintDefinition({
        constraintType: 'COEXISTENCE',
        relationScope: 'ROLE_PERMISSION',
        itemIds: [1, 1],
      }),
    ).toBe('约束成员不能重复')
    expect(
      validateConstraintDefinition({
        constraintType: 'COEXISTENCE',
        relationScope: 'ROLE_PERMISSION',
        itemIds: [1, 2],
      }),
    ).toBeNull()
  })

  it('基数约束边界：负数上下限与下限大于上限被拒绝，上下限相等合法', () => {
    expect(
      validateConstraintDefinition({
        constraintType: 'CARDINALITY',
        relationScope: 'USER_ROLE',
        itemIds: [],
        minCount: -1,
        maxCount: 5,
      }),
    ).toBe('基数下限不能为负数')
    expect(
      validateConstraintDefinition({
        constraintType: 'CARDINALITY',
        relationScope: 'USER_ROLE',
        itemIds: [],
        maxCount: -1,
      }),
    ).toBe('基数上限不能为负数')
    expect(
      validateConstraintDefinition({
        constraintType: 'CARDINALITY',
        relationScope: 'USER_ROLE',
        itemIds: [],
        minCount: 5,
        maxCount: 4,
      }),
    ).toBe('基数下限不能大于上限')
    expect(
      validateConstraintDefinition({
        constraintType: 'CARDINALITY',
        relationScope: 'ROLE_PERMISSION',
        itemIds: [],
        minCount: 2,
        maxCount: 2,
      }),
    ).toBeNull()
  })

  it('解析成员 ID 时去重并忽略非法值', () => {
    expect(parseItemIds('3, 4，4 abc -1 5')).toEqual([3, 4, 5])
  })

  it('领域对象提供类型、范围与可删除性', () => {
    const view = RelationConstraint.from(cardFact)

    expect(view.typeLabel).toBe('基数')
    expect(view.scopeLabel).toBe('用户-角色')
    expect(view.cardinalityLabel).toBe('0 ~ 8')
    expect(view.subjectLabel).toBe('全部')
    expect(view.canDelete).toBe(true)
    expect(describeConstraint(cardFact)).toContain('用户-角色')
  })
})
