/* 文件说明：集中定义权限相关的常量与枚举映射。 */

/**
 * 管理后台前端权限编码。
 *
 * 与 seed.sql 中 ADMIN 系统登记的 iam_permission 主键一一对应，
 * 集中维护可避免页面散落魔法数字。
 */

/** 管理后台登录权限（每个接入系统统一的登录权限约定） */
export const ADMIN_LOGIN_PERMISSION = {
  ID: 10000,
  CODE: 'ADMIN_LOGIN',
} as const

/** 判断权限节点是否为某系统的“登录权限”节点 */
export function isSystemLoginPermission(
  permission: { permissionCode: string; permissionName?: string },
): boolean {
  const code = permission.permissionCode.trim().toUpperCase()
  return (
    code === 'LOGIN'
    || code === 'SYSTEM_LOGIN'
    || code.endsWith('_LOGIN')
    || code.endsWith(':LOGIN')
  )
}

/** 菜单权限：路由与可见性控制 */
export const ADMIN_MENU_PERMISSIONS = {
  HOME: 10001,
  ORGANIZATION: 10002,
  USER: 10003,
  ROLE: 10004,
  GRANT: 10005,
  FUNCTION_PERMISSION: 10006,
  LOGS: 10008,
} as const

/** 菜单权限码：每次菜单切换时交给后端权限接口校验并产生统一日志 */
export const ADMIN_MENU_PERMISSION_CODES = {
  HOME: 'MENU_HOME',
  ORGANIZATION: 'MENU_ORGANIZATION',
  USER: 'MENU_USER',
  ROLE: 'MENU_ROLE',
  GRANT: 'MENU_GRANT',
  FUNCTION_PERMISSION: 'MENU_PERMISSION',
  LOGS: 'MENU_LOG',
} as const

/** 按钮权限：页面操作控制；后端 API 通过外键映射到这些权限 */
export const ADMIN_ACTION_PERMISSIONS = {
  USER_LIST: 20001,
  USER_CREATE: 20002,
  USER_GET: 20003,
  USER_STATUS: 20004,
  ROLE_LIST: 20005,
  ROLE_CREATE: 20006,
  ROLE_GET: 20007,
  ROLE_ASSIGN: 20008,
  ROLE_REVOKE: 20009,
  ROLE_ASSIGN_LIST: 20010,
  SYSTEM_LIST: 20011,
  SYSTEM_CREATE: 20012,
  PERMISSION_CREATE: 20013,
  API_CREATE: 20014,
  ROLE_PERMISSION_BIND: 20015,
  ROLE_PERMISSION_UNBIND: 20016,
  ROLE_PERMISSION_LIST: 20017,
  ORG_TREE: 20018,
  ORG_CREATE: 20019,
  ORG_GET: 20020,
  ORG_CHILDREN: 20021,
  ORG_MOVE: 20022,
  PERMISSION_LIST: 20023,
  API_LIST: 20024,
  API_PERMISSION_BIND: 20025,
  API_PERMISSION_UNBIND: 20026,
  API_PERMISSION_LIST: 20027,
  LOG_LIST: 20029,
  ROLE_UPDATE: 20035,
  ROLE_EXCLUSION_MANAGE: 20036,
  ROLE_CONSTRAINT_MANAGE: 20040,
  ORG_UPDATE: 20037,
  USER_TRANSFER: 20038,
  USER_SENSITIVE_VIEW: 20039,
} as const

export type AdminMenuPermission = (typeof ADMIN_MENU_PERMISSIONS)[keyof typeof ADMIN_MENU_PERMISSIONS]

export const ALL_ADMIN_MENU_PERMISSION_IDS = Object.values(ADMIN_MENU_PERMISSIONS)

export const ALL_ADMIN_ACTION_PERMISSION_IDS = Object.values(ADMIN_ACTION_PERMISSIONS)
