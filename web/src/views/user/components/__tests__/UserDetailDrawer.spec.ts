/* 文件说明：自动化测试：验证用户详情抽屉模块的交互、分支和边界行为。 */

import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import ElementPlus from 'element-plus'
import UserDetailDrawer from '@/views/user/components/UserDetailDrawer.vue'
import { getUser } from '@/api/user.api'
import { listRoles, listUserRoles } from '@/api/role.api'
import { getRolePermissions, listPermissions, listSystems } from '@/api/system.api'
import { ADMIN_ACTION_PERMISSIONS as FP } from '@/constants/permissions'
import { usePermissionStore } from '@/stores/permission.store'

vi.mock('@/api/user.api', () => ({
  getSensitiveUser: vi.fn(),
  getUser: vi.fn(),
}))

vi.mock('@/api/role.api', () => ({
  listRoles: vi.fn(),
  listUserRoles: vi.fn(),
}))

vi.mock('@/api/system.api', () => ({
  getRolePermissions: vi.fn(),
  listPermissions: vi.fn(),
  listSystems: vi.fn(),
}))

vi.mock('@/composables/useOrgTree', () => ({
  useOrgNames: () => ({
    resolve: vi.fn().mockResolvedValue(undefined),
    nameOf: () => '总公司',
  }),
}))

describe('FR-06 用户详情抽屉去操作码与管理角色快捷入口', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    usePermissionStore().setPermissions([FP.ROLE_ASSIGN])
    vi.mocked(getUser).mockResolvedValue({
      id: 4,
      userNo: '004',
      realName: '赵四',
      orgId: 1,
      accountStatus: 'NORMAL',
      isDeleted: 0,
      createdAt: '2026-11-22T10:00:00',
      updatedAt: '2026-11-22T10:00:00',
    })
    vi.mocked(listUserRoles).mockResolvedValue([
      {
        id: 1,
        userId: 4,
        roleId: 10,
        status: 'ACTIVE',
        createdAt: '2026-11-22T10:00:00',
        updatedAt: '2026-11-22T10:00:00',
      },
    ])
    vi.mocked(listRoles).mockResolvedValue([
      {
        id: 10,
        roleName: '教师',
        roleType: 'FUNC',
        status: 'ACTIVE',
        isDeleted: 0,
        createdAt: '2026-11-22T10:00:00',
        updatedAt: '2026-11-22T10:00:00',
      },
    ])
    vi.mocked(listSystems).mockResolvedValue([
      {
        id: 1,
        systemCode: 'ADMIN',
        systemName: '管理后台',
        status: 'ACTIVE',
        isDeleted: 0,
        createdAt: '2026-11-22T10:00:00',
        updatedAt: '2026-11-22T10:00:00',
      },
    ])
    vi.mocked(listPermissions).mockResolvedValue([
      {
        id: 10003,
        systemId: 1,
        permissionCode: 'MENU_USER',
        permissionName: '用户管理',
        permissionType: 'MENU',
        action: 'VIEW',
        sortNo: 1,
        status: 'ACTIVE',
        isDeleted: 0,
        createdAt: '2026-11-22T10:00:00',
        updatedAt: '2026-11-22T10:00:00',
      },
    ])
    vi.mocked(getRolePermissions).mockResolvedValue([
      {
        id: 1,
        roleId: 10,
        permissionId: 10003,
        allowedAction: 'VIEW',
        createdAt: '2026-11-22T10:00:00',
      },
    ])
  })

  it('不展示无意义的授权动作列，且提供管理角色按钮触发 manageRoles 事件', async () => {
    const wrapper = mount(UserDetailDrawer, {
      props: { modelValue: true, userId: 4 },
      global: {
        plugins: [ElementPlus],
        directives: { perm: {} },
        stubs: { teleport: true },
      },
    })
    await flushPromises()

    expect(wrapper.text()).toContain('用户管理')
    expect(wrapper.text()).not.toContain('授权动作')
    expect(wrapper.get('[aria-label="调整用户详情抽屉宽度"]').attributes('aria-valuenow')).toBe(
      '680',
    )

    await wrapper.get('[data-testid="drawer-manage-roles"]').trigger('click')
    expect(wrapper.emitted('manageRoles')?.[0]?.[0]).toMatchObject({ id: 4, userNo: '004' })
  })
})
