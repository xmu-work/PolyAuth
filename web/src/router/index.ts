/* 文件说明：index路由模块，负责路由配置、导航守卫或进入业务页前的访问准备。 */

import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { authApi } from '@/api'
import { allBusinessPaths, hasAdminLoginAccess } from './business-routes'
import { ensureAccessReady, isAccessReady, installBusinessRoutes } from './access'
import { useAppStore } from '@/stores/app.store'
import { useAuthStore } from '@/stores/auth.store'
import { usePermissionStore } from '@/stores/permission.store'

const publicRoutes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'LoginPage',
    component: () => import('@/views/login/LoginPage.vue'),
    meta: { title: '登录', public: true },
  },
  {
    path: '/403',
    name: 'ForbiddenPage',
    component: () => import('@/views/error/ForbiddenPage.vue'),
    meta: { title: '无访问权限', public: true },
  },
  {
    path: '/500',
    name: 'ServerErrorPage',
    component: () => import('@/views/error/ServerErrorPage.vue'),
    meta: { title: '服务异常', public: true },
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFoundPage',
    component: () => import('@/views/error/NotFoundPage.vue'),
    meta: { title: '页面不存在', public: true },
  },
]

export const router = createRouter({
  history: createWebHistory(),
  routes: publicRoutes,
  scrollBehavior: () => ({ top: 0 }),
})

let guardsInstalled = false

/** 封装 installRouterGuards 对应的辅助计算、转换或状态操作。 */
export function installRouterGuards(): void {
  if (guardsInstalled) {
    return
  }
  guardsInstalled = true

  router.beforeEach(async (to, from) => {
    const authStore = useAuthStore()
    authStore.restore()
    const requestedBusinessPath =
      to.name === 'NotFoundPage' && (allBusinessPaths.has(to.path) || to.path === '/')

    if (to.meta.public === true && !requestedBusinessPath) {
      if (
        to.name === 'LoginPage' &&
        authStore.hasValidSession &&
        isAccessReady() &&
        hasAdminLoginAccess(usePermissionStore().permissionIds, true)
      ) {
        return { path: '/', replace: true }
      }
      return true
    }

    if (!authStore.hasValidSession && (requestedBusinessPath || to.name !== 'LoginPage')) {
      return {
        name: 'LoginPage',
        query: { redirect: to.fullPath },
        replace: true,
      }
    }

    const readyBeforeNavigation = isAccessReady()
    try {
      await ensureAccessReady(router)
    } catch {
      authStore.clearSession()
      return {
        name: 'LoginPage',
        query: { redirect: to.fullPath },
        replace: true,
      }
    }

    // 动态路由刚注册时，重新解析当前 URL，避免首屏误匹配兜底路由。
    if (!readyBeforeNavigation) {
      return { path: to.fullPath, replace: true }
    }

    const permissionStore = usePermissionStore()
    installBusinessRoutes(router)

    if (!hasAdminLoginAccess(permissionStore.permissionIds, true)) {
      return { name: 'ForbiddenPage', replace: true }
    }

    if (to.name === 'NotFoundPage' && (allBusinessPaths.has(to.path) || to.path === '/')) {
      return { name: 'ForbiddenPage', replace: true }
    }

    if (to.meta.permissionId !== undefined) {
      if (!permissionStore.canAccess(to.meta.permissionId)) {
        return { name: 'ForbiddenPage', replace: true }
      }
    }

    // 统一在路由守卫校验菜单权限码，覆盖侧栏、顶栏 Tab 与历史导航并避免重复请求。
    if (to.meta.permissionCode !== undefined && (to.path !== from.path || !from.name)) {
      try {
        const allowed = await authApi.checkPermission(to.meta.permissionCode)
        if (!allowed) {
          return { name: 'ForbiddenPage', replace: true }
        }
      } catch {
        return false
      }
    }

    return true
  })

  router.afterEach((to) => {
    useAppStore().addTab(to)
  })
}

export default router
