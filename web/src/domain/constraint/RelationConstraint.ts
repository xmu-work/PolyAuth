/* 文件说明：RelationConstraint模块，负责该文件所对应功能的实现与对外协作。 */

import type {
  ConstraintType,
  RelationConstraint as RelationConstraintData,
  RelationScope,
} from '@/types/constraint.types'
import {
  CONSTRAINT_TYPE_LABELS,
  RELATION_SCOPE_LABELS,
  describeConstraint,
} from '@/functional/constraint/constraintEvaluator'

/**
 * 面向对象的关系约束视图模型。
 *
 * <p>把后端 DTO 包装成具有行为与只读访问器的领域对象；模板只依赖该对象，
 * 不直接散落后端字段判断。
 */
export class RelationConstraint {
  private constructor(private readonly data: RelationConstraintData) {}

  /** 封装 from 对应的辅助计算、转换或状态操作。 */
  static from(data: RelationConstraintData): RelationConstraint {
    return new RelationConstraint(data)
  }

  get id(): number {
    return this.data.constraintId
  }

  get type(): ConstraintType {
    return this.data.constraintType
  }

  get scope(): RelationScope {
    return this.data.relationScope
  }

  get typeLabel(): string {
    return CONSTRAINT_TYPE_LABELS[this.data.constraintType]
  }

  get scopeLabel(): string {
    return RELATION_SCOPE_LABELS[this.data.relationScope]
  }

  get itemIds(): number[] {
    return [...this.data.itemIds]
  }

  get subjectLabel(): string {
    return this.data.subjectId == null ? '全部' : String(this.data.subjectId)
  }

  get cardinalityLabel(): string {
    if (this.data.constraintType !== 'CARDINALITY') {
      return '—'
    }
    return `${this.data.minCount ?? 0} ~ ${this.data.maxCount ?? '∞'}`
  }

  get minCount(): number | null {
    return this.data.minCount
  }

  get maxCount(): number | null {
    return this.data.maxCount
  }

  get rawDescription(): string {
    return this.data.description?.trim() ?? ''
  }

  get description(): string {
    return this.rawDescription || describeConstraint(this.data)
  }

  get isLegacy(): boolean {
    return this.data.constraintId <= 0
  }

  get canDelete(): boolean {
    return !this.isLegacy
  }

  /** 是否涉及给定角色（互斥/共现成员或角色-权限约束主体）。 */
  involvesRole(roleId: number): boolean {
    if (this.data.relationScope === 'ROLE_PERMISSION') {
      return this.data.subjectId === roleId
    }
    return this.data.itemIds.includes(roleId)
  }
}
