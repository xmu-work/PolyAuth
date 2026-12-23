/* 文件说明：全局指令入口，统一安装权限等 Vue 自定义指令。 */

import type { App } from 'vue'
import vPerm from './perm'

/** 注册新的资源或组件并保存登记信息。 */
export function registerDirectives(app: App): void {
  app.directive('perm', vPerm)
}
