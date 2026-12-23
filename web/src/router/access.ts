/* 文件说明：访问路由模块，负责路由配置、导航守卫或进入业务页前的访问准备。 */

import type { Router } from 'vue-router'
import {
  BUSINESS_LAYOUT_ROUTE_NAME,
  createBusinessRoute,
  hasAdminLoginAccess,
} from './business-routes'
import { useAuthStore } from '@/stores/auth.store'
import { usePermissionStore } from '@/stores/permission.store'

let accessReady = false
let bootstrapPromise: Promise<void> | null = null
let routerInstance: Router | null = null

/** 移除业务路由。 */
function removeBusinessRoute(router: Router): void {
  if (router.hasRoute(BUSINESS_LAYOUT_ROUTE_NAME)) {
    router.removeRoute(BUSINESS_LAYOUT_ROUTE_NAME)
  }
}

/** 安装业务路由。 */
export function installBusinessRoutes(router: Router): void {
  const permissionStore = usePermissionStore()
  removeBusinessRoute(router)
  const route = createBusinessRoute(permissionStore.permissionIds)
  if (route) {
    router.addRoute(route)
  }
}

/** 判断当前对象是否满足 isAccessReady 所描述的条件。 */
export function isAccessReady(): boolean {
  return accessReady
}

/** 首次进入受保护页面时恢复会话、拉取权限并注册动态路由。 */
export async function ensureAccessReady(router: Router): Promise<void> {
  routerInstance = router
  if (accessReady) {
    return
  }
  if (bootstrapPromise) {
    return bootstrapPromise
  }

  bootstrapPromise = (async () => {
    const authStore = useAuthStore()
    const permissionStore = usePermissionStore()
    authStore.restore()

    if (
      !authStore.hasValidSession ||
      authStore.userId === null ||
      !(await authStore.validateRemote())
    ) {
      authStore.clearSession()
      permissionStore.reset()
      removeBusinessRoute(router)
      throw new Error('登录状态已失效')
    }

    await permissionStore.fetchPermissions(authStore.userId)
    installBusinessRoutes(router)
    accessReady = true
  })()

  try {
    await bootstrapPromise
  } finally {
    bootstrapPromise = null
  }
}

/** 登录后立即拉取管理后台权限并确认至少存在一个可访问菜单。 */
export async function prepareAccessAfterLogin(router: Router): Promise<boolean> {
  routerInstance = router
  const authStore = useAuthStore()
  const permissionStore = usePermissionStore()
  if (!authStore.hasValidSession || authStore.userId === null) {
    removeBusinessRoute(router)
    accessReady = false
    return false
  }

  await permissionStore.fetchPermissions(authStore.userId)
  if (!hasAdminLoginAccess(permissionStore.permissionIds, true)) {
    removeBusinessRoute(router)
    accessReady = false
    return false
  }

  installBusinessRoutes(router)
  accessReady = true
  return true
}

/** 手动或轮询刷新权限；返回权限集合是否发生变化。 */
export async function refreshAccessRoutes(silent = false): Promise<boolean> {
  const authStore = useAuthStore()
  if (!authStore.hasValidSession || authStore.userId === null) {
    return false
  }
  const permissionStore = usePermissionStore()
  const changed = await permissionStore.fetchPermissions(authStore.userId, silent)
  if ((changed || routerInstance) && routerInstance) {
    installBusinessRoutes(routerInstance)
  }
  return changed
}

/** 重置当前状态并恢复初始值。 */
export function resetAccessState(): void {
  if (routerInstance) {
    removeBusinessRoute(routerInstance)
  }
  usePermissionStore().reset()
  accessReady = false
  bootstrapPromise = null
}
