/* 文件说明：系统 API 模块，集中封装对应后端端点的请求参数、响应类型和调用方法。 */

import { deleteForm, deleteJson, get, postForm, postJson } from '@/utils/request'
import type {
  Api,
  ApiCreatePayload,
  Permission,
  PermissionCreatePayload,
  RolePermission,
  RolePermissionBindPayload,
  System,
  SystemCreatePayload,
} from '@/types/system.types'

/** 查询系统。 */
export function listSystems(): Promise<System[]> {
  return get<System[]>('/systems')
}

/** 创建系统。 */
export function createSystem(payload: SystemCreatePayload): Promise<System> {
  return postForm<System>('/systems', payload)
}

/** 查询权限。 */
export function listPermissions(systemId: number): Promise<Permission[]> {
  return get<Permission[]>('/permissions', { systemId })
}

/** 创建权限。 */
export function createPermission(payload: PermissionCreatePayload): Promise<Permission> {
  return postForm<Permission>('/permissions', payload)
}

/** 查询接口。 */
export function listApis(systemId: number): Promise<Api[]> {
  return get<Api[]>('/apis', { systemId })
}

/** 创建接口。 */
export function createApi(payload: ApiCreatePayload): Promise<Api> {
  return postForm<Api>('/apis', payload)
}

/** 封装 bindApiToPermission 对应的辅助计算、转换或状态操作。 */
export function bindApiToPermission(permissionId: number, apiId: number): Promise<Api> {
  return postForm<Api>(`/permissions/${permissionId}/apis/${apiId}`)
}

/** 获取权限接口。 */
export function getPermissionApis(permissionId: number): Promise<Api[]> {
  return get<Api[]>(`/permissions/${permissionId}/apis`)
}

/** 封装 unbindApiFromPermission 对应的辅助计算、转换或状态操作。 */
export function unbindApiFromPermission(
  permissionId: number,
  apiId: number,
): Promise<void> {
  return deleteForm<void>(`/permissions/${permissionId}/apis/${apiId}`)
}

/** 绑定角色权限。 */
export function bindRolePermissions(payload: RolePermissionBindPayload): Promise<void> {
  return postJson<void>(`/roles/${payload.roleId}/permissions`, payload.permissionIds, {
    allowedAction: payload.allowedAction,
  })
}

/** 获取角色权限。 */
export function getRolePermissions(roleId: number): Promise<RolePermission[]> {
  return get<RolePermission[]>(`/roles/${roleId}/permissions`)
}

/** 解绑角色权限。 */
export function unbindRolePermissions(roleId: number, permissionIds: number[]): Promise<void> {
  return deleteJson<void>(`/roles/${roleId}/permissions`, permissionIds)
}
