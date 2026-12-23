/* 文件说明：令牌存储工具模块，集中实现可复用且与页面解耦的处理逻辑。 */

/**
 * 会话存储（契约 5.2-1：组件禁止直触 localStorage，只允许经本模块与 auth store 读写）
 * 安全契约 10.4：token 不出现在 URL、不进日志、不打点上报
 */

const KEY_ACCESS_TOKEN = 'iam.accessToken'
const KEY_USER_ID = 'iam.userId'
const KEY_DISPLAY_NAME = 'iam.displayName'
const KEY_EXPIRES_AT = 'iam.expiresAt'

export interface SessionSnapshot {
  accessToken: string | null
  /** 登录响应 userId 为 String（契约 3.2），写入会话时统一 Number() 归一 */
  userId: number | null
  /** 脱敏展示名（契约 5.2-7：无 profile 端点，以登录响应存档为准） */
  displayName: string | null
  /** 到期时间戳（毫秒），由 expiresIn 换算 */
  expiresAt: number | null
}

export interface SessionInput {
  accessToken: string
  userId: number
  displayName: string
  /** 令牌有效期（秒），登录响应 expiresIn=7200 */
  expiresIn: number
}

export const tokenStorage = {
  /** 保存目标数据并返回持久化结果。 */
  save(session: SessionInput): void {
    localStorage.setItem(KEY_ACCESS_TOKEN, session.accessToken)
    localStorage.setItem(KEY_USER_ID, String(session.userId))
    localStorage.setItem(KEY_DISPLAY_NAME, session.displayName)
    localStorage.setItem(KEY_EXPIRES_AT, String(Date.now() + session.expiresIn * 1000))
  },

  /** 获取访问令牌。 */
  getAccessToken(): string | null {
    return localStorage.getItem(KEY_ACCESS_TOKEN)
  },

  /** 读取当前存储状态并生成独立快照。 */
  snapshot(): SessionSnapshot {
    const userId = localStorage.getItem(KEY_USER_ID)
    const expiresAt = localStorage.getItem(KEY_EXPIRES_AT)
    return {
      accessToken: localStorage.getItem(KEY_ACCESS_TOKEN),
      userId: userId === null ? null : Number(userId),
      displayName: localStorage.getItem(KEY_DISPLAY_NAME),
      expiresAt: expiresAt === null ? null : Number(expiresAt),
    }
  },

  /** 判断当前对象是否满足 isExpired 所描述的条件。 */
  isExpired(now = Date.now()): boolean {
    const expiresAt = localStorage.getItem(KEY_EXPIRES_AT)
    return expiresAt !== null && Number(expiresAt) <= now
  },

  /** 清理目标状态并恢复为空值。 */
  clear(): void {
    localStorage.removeItem(KEY_ACCESS_TOKEN)
    localStorage.removeItem('iam.refreshToken')
    localStorage.removeItem(KEY_USER_ID)
    localStorage.removeItem(KEY_DISPLAY_NAME)
    localStorage.removeItem(KEY_EXPIRES_AT)
  },
}
