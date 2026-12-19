import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import OrganizationPage from '@/views/organization/OrganizationPage.vue'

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

  it('NFR-12 放大所选区域时只改变该区域的显示倍率', async () => {
    localStorage.clear()
    const wrapper = mountOrganizationPage()

    await wrapper.get('[data-workspace-region="org-tree"]').trigger('click')
    await wrapper.get('[aria-label="放大所选区域"]').trigger('click')

    const treeRegion = wrapper.get('[data-workspace-region="org-tree"]')
    expect(treeRegion.attributes('style')).toContain('--workspace-region-zoom: 1.05')
    expect(wrapper.get('[data-workspace-region="org-detail"]').attributes('style')).not.toContain(
      '--workspace-region-zoom: 1.05',
    )
  })

  it('NFR-12 可以将所选区域单独展开并还原到并排视图', async () => {
    localStorage.clear()
    const wrapper = mountOrganizationPage()

    await wrapper.get('[data-workspace-region="org-detail"]').trigger('click')
    await wrapper.get('[aria-label="单独展开所选区域"]').trigger('click')

    expect(wrapper.get('[data-workspace-region="org-detail"]').classes()).toContain('is-maximized')
    expect(wrapper.get('[data-workspace-region="org-detail"]').attributes('style')).toContain(
      'position: fixed',
    )

    await wrapper.get('[aria-label="还原所选区域"]').trigger('click')
    expect(wrapper.get('[data-workspace-region="org-detail"]').classes()).not.toContain(
      'is-maximized',
    )
  })

  it('NFR-12 还原全部区域时同时恢复拖动过的分栏宽度', async () => {
    localStorage.clear()
    const wrapper = mountOrganizationPage()
    const separator = wrapper.get('[role="separator"]')

    await separator.trigger('keydown', { key: 'ArrowRight' })
    expect(separator.attributes('aria-valuenow')).toBe('372')

    const resetAllButton = wrapper
      .findAll('button')
      .find((button) => button.text().includes('还原全部区域'))
    await resetAllButton?.trigger('click')

    expect(wrapper.get('[role="separator"]').attributes('aria-valuenow')).toBe('360')
  })
})
