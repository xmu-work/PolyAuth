/* 文件说明：自动化测试：验证管理登录访问模块的交互、分支和边界行为。 */

import { describe, expect, it } from 'vitest'
import {
  ADMIN_LOGIN_PERMISSION,
  ADMIN_MENU_PERMISSIONS,
  isSystemLoginPermission,
} from '@/constants/permissions'
import { hasAdminLoginAccess } from '@/router/business-routes'

describe('FR-36 系统登录权限识别与管理后台登录判定', () => {
  it('准确识别各类系统的登录权限编码，不误判普通菜单与按钮', () => {
    expect(isSystemLoginPermission({ permissionCode: 'ADMIN_LOGIN' })).toBe(true)
    expect(isSystemLoginPermission({ permissionCode: 'COURSE_LOGIN' })).toBe(true)
    expect(isSystemLoginPermission({ permissionCode: 'LOGIN' })).toBe(true)
    expect(isSystemLoginPermission({ permissionCode: 'SYSTEM_LOGIN' })).toBe(true)
    expect(isSystemLoginPermission({ permissionCode: 'MENU_USER' })).toBe(false)
    expect(isSystemLoginPermission({ permissionCode: 'USER_CREATE' })).toBe(false)
  })

  it('当系统启用了显式登录权限要求时，必须同时拥有 ADMIN_LOGIN 才放行', () => {
    const onlyMenu = new Set<number>([ADMIN_MENU_PERMISSIONS.HOME])
    const loginAndMenu = new Set<number>([
      ADMIN_LOGIN_PERMISSION.ID,
      ADMIN_MENU_PERMISSIONS.HOME,
    ])
    const onlyLogin = new Set<number>([ADMIN_LOGIN_PERMISSION.ID])

    // 显式要求登录权限时，无 ADMIN_LOGIN 拒绝
    expect(hasAdminLoginAccess(onlyMenu, true)).toBe(false)
    // 仅有登录权限而无任何菜单时也不可进入空壳后台
    expect(hasAdminLoginAccess(onlyLogin, true)).toBe(false)
    // 同时具备登录权限与至少一个菜单时放行
    expect(hasAdminLoginAccess(loginAndMenu, true)).toBe(true)
    // 兼容模式（后端尚未初始化 ADMIN_LOGIN 节点）下，具备菜单权限仍可放行
    expect(hasAdminLoginAccess(onlyMenu, false)).toBe(true)
  })
})
