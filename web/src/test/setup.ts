/* 文件说明：前端测试环境配置，负责注册测试所需的公共运行时支持。 */

import { vi } from 'vitest'

Object.defineProperty(window, 'scrollTo', {
  configurable: true,
  value: vi.fn(),
  writable: true,
})
