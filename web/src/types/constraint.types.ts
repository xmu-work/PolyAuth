/* 文件说明：定义约束相关的前端 TypeScript 数据契约。 */

/** RBAC2 关系约束类型。 */
export type ConstraintType = 'CARDINALITY' | 'MUTEX' | 'COEXISTENCE'

/** 约束作用的关系域。 */
export type RelationScope = 'USER_ROLE' | 'ROLE_PERMISSION'

/** 后端返回的关系约束。 */
export interface RelationConstraint {
  constraintId: number
  constraintType: ConstraintType
  relationScope: RelationScope
  subjectId: number | null
  itemIds: number[]
  minCount: number | null
  maxCount: number | null
  enabled: boolean
  description?: string | null
}

/** 新建约束请求。 */
export interface RelationConstraintCreatePayload {
  constraintType: ConstraintType
  relationScope: RelationScope
  subjectId?: number
  itemIds?: number[]
  minCount?: number
  maxCount?: number
  description?: string
}
