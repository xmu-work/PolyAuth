/* 文件说明：自动化测试：验证角色页面模块的交互、分支和边界行为。 */

import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import ElementPlus from 'element-plus'
import RolePage from '@/views/role/RolePage.vue'
import { getRole, listRoleAssignments, listRoleExclusions, listRoles } from '@/api/role.api'
import { getRolePermissions, listPermissions, listSystems } from '@/api/system.api'
import { ADMIN_MENU_PERMISSIONS } from '@/constants/permissions'
import { usePermissionStore } from '@/stores/permission.store'
import type { Role } from '@/types/role.types'

vi.mock('@/api/role.api', () => ({
  getRole: vi.fn(),
  listRoles: vi.fn(),
  listRoleAssignments: vi.fn(),
  listRoleExclusions: vi.fn(),
  createRole: vi.fn(),
  updateRole: vi.fn(),
  deleteRole: vi.fn(),
  bindRoleExclusion: vi.fn(),
  unbindRoleExclusion: vi.fn(),
}))

vi.mock('@/api/system.api', () => ({
  bindRolePermissions: vi.fn(),
  getRolePermissions: vi.fn(),
  listPermissions: vi.fn(),
  listSystems: vi.fn(),
  unbindRolePermissions: vi.fn(),
}))

vi.mock('@/router/access', () => ({
  refreshAccessRoutes: vi.fn(),
}))

const sampleRole: Role = {
  id: 12,
  roleCode: 'TESTER',
  roleName: '测试角色',
  roleType: 'FUNC',
  parentIds: [],
  status: 'ACTIVE',
  isDeleted: 0,
  createdAt: '2026-11-22T10:00:00',
  updatedAt: '2026-11-22T10:00:00',
}

describe('FR-12 角色管理页面详情与标签页', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    // 仅有菜单权限（无独立读按钮权限）也应能正常查看角色列表、详情、权限与成员
    usePermissionStore().setPermissions([ADMIN_MENU_PERMISSIONS.ROLE])
    vi.mocked(listRoles).mockResolvedValue([sampleRole])
    vi.mocked(getRole).mockResolvedValue(sampleRole)
    vi.mocked(listRoleAssignments).mockResolvedValue([])
    vi.mocked(listRoleExclusions).mockResolvedValue([])
    vi.mocked(listSystems).mockResolvedValue([])
    vi.mocked(listPermissions).mockResolvedValue([])
    vi.mocked(getRolePermissions).mockResolvedValue([])
  })

  it('仅有角色管理菜单权限时可点击详情，并通过标签页直接展示角色权限与成员', async () => {
    const wrapper = mount(RolePage, {
      global: {
        plugins: [ElementPlus],
        directives: { perm: {} },
      },
    })
    await flushPromises()

    const detailButton = wrapper
      .findAll('button')
      .find((button) => button.text().includes('详情'))
    expect(detailButton).toBeDefined()
    expect(detailButton?.attributes('disabled')).toBeUndefined()

    await detailButton?.trigger('click')
    await flushPromises()

    expect(wrapper.find('.el-tabs').exists()).toBe(true)
    expect(wrapper.text()).toContain('角色详情')
    expect(wrapper.text()).toContain('角色权限')
    expect(wrapper.text()).toContain('角色成员')
    expect(wrapper.text()).toContain('继承、启停与互斥')
    expect(wrapper.text()).not.toContain('选择要查看的功能')
  })

  it('NFR-12 角色详情页合并为单一工作区并通过顶部标签切换', async () => {
    localStorage.clear()
    const wrapper = mount(RolePage, {
      global: {
        plugins: [ElementPlus],
        directives: { perm: {} },
      },
    })
    await flushPromises()

    const detailButton = wrapper
      .findAll('button')
      .find((button) => button.text().includes('详情'))
    await detailButton?.trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-workspace-region="role-detail"]').exists()).toBe(true)
    expect(wrapper.find('[data-workspace-region="role-config"]').exists()).toBe(false)
    expect(wrapper.find('[aria-label="调整角色概览高度"]').exists()).toBe(false)
    expect(wrapper.find('.el-tabs').exists()).toBe(true)
    expect(wrapper.find('[aria-label="所选区域显示控制"]').exists()).toBe(false)
  })

  it('NFR-12 角色列表页可以放大和单独展开查看', async () => {
    localStorage.clear()
    const wrapper = mount(RolePage, {
      global: {
        plugins: [ElementPlus],
        directives: { perm: {} },
      },
    })
    await flushPromises()

    expect(wrapper.find('[data-workspace-region="role-list"]').exists()).toBe(true)
    expect(wrapper.find('[aria-label="所选区域显示控制"]').exists()).toBe(false)
  })
})
