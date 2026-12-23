/* 文件说明：组织 API 模块，集中封装对应后端端点的请求参数、响应类型和调用方法。 */

import { get, postForm, putForm } from '@/utils/request'
import type {
  Org,
  OrgCreatePayload,
  OrgMovePayload,
  OrgUpdatePayload,
} from '@/types/org.types'

/** 获取组织树。 */
export function getOrgTree(rootId?: number): Promise<Org[]> {
  return get<Org[]>('/organizations', rootId === undefined ? undefined : { rootId })
}

/** 获取组织。 */
export function getOrg(orgId: number): Promise<Org> {
  return get<Org>(`/organizations/${orgId}`)
}

/** 获取目标数据并返回给调用方。 */
export function getOrgChildren(orgId: number): Promise<Org[]> {
  return get<Org[]>(`/organizations/${orgId}/children`)
}

/** 创建组织。 */
export function createOrg(payload: OrgCreatePayload): Promise<Org> {
  return postForm<Org>('/organizations', payload)
}

/** 封装 moveOrg 对应的辅助计算、转换或状态操作。 */
export function moveOrg(orgId: number, payload: OrgMovePayload): Promise<Org> {
  return putForm<Org>(`/organizations/${orgId}/parent`, payload)
}

/** 修改组织名称、排序、负责人和启停状态。 */
export function updateOrg(orgId: number, payload: OrgUpdatePayload): Promise<Org> {
  return putForm<Org>(`/organizations/${orgId}`, payload)
}
