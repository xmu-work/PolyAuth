import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import AuditPage from '@/views/audit/AuditPage.vue'

describe('NFR-12 审计日志工作区', () => {
  it('NFR-12 日志表格可以放大和单独展开查看', () => {
    localStorage.clear()
    const wrapper = mount(AuditPage, {
      global: {
        stubs: {
          AuditTableCard: { template: '<div data-testid="audit-table">日志表格</div>' },
          AuditDetailDrawer: { template: '<div />' },
        },
      },
    })

    expect(wrapper.get('[data-workspace-region="audit-table"]').text()).toContain('日志表格')
    expect(wrapper.get('[aria-label="所选区域显示控制"]').text()).toContain('当前区域')
  })
})
