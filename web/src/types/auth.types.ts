/* 文件说明：定义认证相关的前端 TypeScript 数据契约。 */

import type { AccountStatusCode } from '@/constants/enums'

export interface LoginPayload {
  username: string
  password: string
  systems: string[]
}

export interface LoginResponse {
  accessToken: string
  tokenType: 'Bearer'
  expiresIn: number
  /** 后端 DTO 为 String，写入会话前由前端统一归一为 number（契约 3.2） */
  userId: string
  displayName: string
  accountStatus: AccountStatusCode
}

export interface ChangePasswordPayload {
  oldPassword: string
  newPassword: string
}
