/* 文件说明：定义路由相关的前端 TypeScript 数据契约。 */

import 'vue-router'

export {}

declare module 'vue-router' {
  interface RouteMeta {
    title?: string
    description?: string
    icon?: string
    public?: boolean
    permissionId?: number
    permissionCode?: string
  }
}
