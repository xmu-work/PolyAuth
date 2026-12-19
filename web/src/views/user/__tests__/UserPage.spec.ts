import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import UserPage from '@/views/user/UserPage.vue'

describe('NFR-12 用户管理工作区', () => {
  it('NFR-12 用户页可以调整组织筛选宽度，并分别查看两块区域', () => {
    localStorage.clear()
    const wrapper = mount(UserPage, {
      global: {
        stubs: {
          OrgFilterTree: { template: '<div data-testid="user-org-tree">组织筛选</div>' },
          UserTableCard: { template: '<div data-testid="user-table">用户列表</div>' },
          UserCreateDialog: { template: '<div />' },
          UserSealDialog: { template: '<div />' },
          UserDetailDrawer: { template: '<div />' },
          UserRoleGrantDialog: { template: '<div />' },
          UserTransferDialog: { template: '<div />' },
        },
      },
    })

    expect(wrapper.get('[role="separator"]').attributes('aria-label')).toBe('调整组织筛选宽度')
    expect(wrapper.get('[data-workspace-region="user-org"]').text()).toContain('组织筛选')
    expect(wrapper.get('[data-workspace-region="user-table"]').text()).toContain('用户列表')
    expect(wrapper.get('[aria-label="所选区域显示控制"]').text()).toContain('当前区域')
  })
})
