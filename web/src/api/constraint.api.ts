import { deleteForm, get, postJson } from '@/utils/request'
import type {
  RelationConstraint,
  RelationConstraintCreatePayload,
  RelationScope,
} from '@/types/constraint.types'

/** 查询关系约束，可按关系域过滤。 */
export function listConstraints(scope?: RelationScope): Promise<RelationConstraint[]> {
  return get<RelationConstraint[]>('/constraints', scope ? { scope } : undefined)
}

/** 新建基数 / 互斥 / 共现约束。 */
export function createConstraint(
  payload: RelationConstraintCreatePayload,
): Promise<RelationConstraint> {
  return postJson<RelationConstraint>('/constraints', payload)
}

/** 删除约束。 */
export function deleteConstraint(constraintId: number): Promise<void> {
  return deleteForm<void>(`/constraints/${constraintId}`)
}
