/* 文件说明：自动化测试：验证审计详情抽屉模块的交互、分支和边界行为。 */

import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import ElementPlus from 'element-plus'
import AuditDetailDrawer from '@/views/audit/components/AuditDetailDrawer.vue'

describe('NFR-12 日志详情抽屉宽度调整', () => {
  it('NFR-12 日志详情抽屉提供可通过鼠标和键盘调整宽度的分隔手柄', () => {
    localStorage.clear()
    const wrapper = mount(AuditDetailDrawer, {
      props: {
        log: null,
        modelValue: true,
      },
      global: {
        plugins: [ElementPlus],
        stubs: { teleport: true },
      },
    })

    const handle = wrapper.get('[aria-label="调整日志详情抽屉宽度"]')
    expect(handle.attributes('role')).toBe('separator')
    expect(handle.attributes('aria-orientation')).toBe('vertical')
    expect(handle.attributes('aria-valuenow')).toBe('520')
  })

  it('NFR-12 向左拖动抽屉边缘时扩大抽屉并记住新宽度', async () => {
    localStorage.clear()
    const wrapper = mount(AuditDetailDrawer, {
      props: {
        log: null,
        modelValue: true,
      },
      global: {
        plugins: [ElementPlus],
        stubs: { teleport: true },
      },
    })
    const handle = wrapper.get('[aria-label="调整日志详情抽屉宽度"]')

    await handle.trigger('pointerdown', { button: 0, clientX: 300, pointerId: 1 })
    await handle.trigger('pointermove', { clientX: 200, pointerId: 1 })
    await handle.trigger('pointerup', { clientX: 200, pointerId: 1 })

    expect(wrapper.get('[aria-label="调整日志详情抽屉宽度"]').attributes('aria-valuenow')).toBe(
      '620',
    )
    expect(localStorage.getItem('iam.workspace.audit.detail.drawer.size')).toBe('620')
  })
})
