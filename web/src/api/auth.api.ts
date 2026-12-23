/* 文件说明：认证 API 模块，集中封装对应后端端点的请求参数、响应类型和调用方法。 */

import { get, postForm, postJson, putForm } from '@/utils/request'
import type { ChangePasswordPayload, LoginPayload, LoginResponse } from '@/types/auth.types'

/** 提交登录凭证并建立访问会话。 */
export function login(payload: LoginPayload): Promise<LoginResponse> {
  return postJson<LoginResponse>('/auth/login', payload)
}

/** 通知后端注销当前会话并清理本地登录状态。 */
export function logout(): Promise<void> {
  return postForm<void>('/auth/logout')
}

/** 校验会话。 */
export function validateSession(): Promise<boolean> {
  return get<boolean>('/auth/validate')
}

/** 校验当前用户是否具有指定前端权限码；菜单切换时调用。 */
export async function checkPermission(permissionCode: string): Promise<boolean> {
  const result = await get<{ allowed: boolean }>(
    `/auth/permissions/${encodeURIComponent(permissionCode)}`,
  )
  return result.allowed
}

/** 修改密码。 */
export function changePassword(payload: ChangePasswordPayload): Promise<void> {
  return putForm<void>('/auth/password', payload)
}
