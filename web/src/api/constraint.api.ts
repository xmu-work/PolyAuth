/* 文件说明：约束 API 模块，集中封装对应后端端点的请求参数、响应类型和调用方法。 */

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
