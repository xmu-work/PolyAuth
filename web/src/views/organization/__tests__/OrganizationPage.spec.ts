/* 文件说明：自动化测试：验证组织页面模块的交互、分支和边界行为。 */

import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import OrganizationPage from '@/views/organization/OrganizationPage.vue'

/** 封装 mountOrganizationPage 对应的辅助计算、转换或状态操作。 */
function mountOrganizationPage() {
  return mount(OrganizationPage, {
    global: {
      stubs: {
        OrgTreeCard: { template: '<div data-testid="org-tree">组织列表</div>' },
        OrgDetailCard: { template: '<div data-testid="org-detail">组织详情</div>' },
        OrgCreateDialog: { template: '<div />' },
      },
    },
  })
}

describe('NFR-12 管理界面可调整工作区', () => {
  it('NFR-12 组织工作区提供可访问的宽度调节分隔线', () => {
    const wrapper = mountOrganizationPage()

    const separator = wrapper.get('[role="separator"]')
    expect(separator.attributes('aria-label')).toBe('调整组织列表宽度')
    expect(separator.attributes('aria-orientation')).toBe('vertical')
  })

  it('NFR-12 不再展示缩放与单独展开工具栏', () => {
    localStorage.clear()
    const wrapper = mountOrganizationPage()

    expect(wrapper.find('[aria-label="所选区域显示控制"]').exists()).toBe(false)
    expect(wrapper.find('[data-workspace-region="org-tree"]').exists()).toBe(true)
    expect(wrapper.find('[data-workspace-region="org-detail"]').exists()).toBe(true)
  })
})
