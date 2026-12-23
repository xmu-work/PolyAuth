/* 文件说明：自动化测试：验证UserTableCard模块的交互、分支和边界行为。 */

import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import ElementPlus from 'element-plus'
import UserTableCard from '@/views/user/components/UserTableCard.vue'
import { listRoles, listUserRoles } from '@/api/role.api'
import { listUsers } from '@/api/user.api'
import { ADMIN_ACTION_PERMISSIONS as FP } from '@/constants/permissions'
import { usePermissionStore } from '@/stores/permission.store'
import type { Role, UserRole } from '@/types/role.types'
import type { User } from '@/types/user.types'

vi.mock('@/api/user.api', () => ({
  changeUserStatus: vi.fn(),
  listUsers: vi.fn(),
}))

vi.mock('@/api/role.api', () => ({
  listRoles: vi.fn(),
  listUserRoles: vi.fn(),
}))

vi.mock('@/composables/useOrgTree', () => ({
  useOrgNames: () => ({
    resolve: vi.fn().mockResolvedValue(undefined),
    nameOf: () => '信息中心',
  }),
}))

/** 构建用户。 */
function buildUser(id: number, userNo: string, realName: string): User {
  return {
    id,
    userNo,
    realName,
    orgId: 2,
    post: '讲师',
    accountStatus: 'NORMAL',
    isDeleted: 0,
    createdAt: '2026-11-22T10:00:00',
    updatedAt: '2026-11-22T10:00:00',
  }
}

const roles: Role[] = [
  {
    id: 10,
    roleName: '教师',
    roleType: 'FUNC',
    status: 'ACTIVE',
    isDeleted: 0,
    createdAt: '2026-11-22T10:00:00',
    updatedAt: '2026-11-22T10:00:00',
  },
  {
    id: 11,
    roleName: '测试角色',
    roleType: 'FUNC',
    status: 'ACTIVE',
    isDeleted: 0,
    createdAt: '2026-11-22T10:00:00',
    updatedAt: '2026-11-22T10:00:00',
  },
]

const grants: UserRole[] = [
  {
    id: 1,
    userId: 2,
    roleId: 10,
    status: 'ACTIVE',
    createdAt: '2026-11-22T10:00:00',
    updatedAt: '2026-11-22T10:00:00',
  },
  {
    id: 2,
    userId: 2,
    roleId: 11,
    status: 'REVOKED',
    createdAt: '2026-11-22T10:00:00',
    updatedAt: '2026-11-22T10:00:00',
  },
]

describe('FR-06/FR-14 用户管理列表展示角色、支持关键字搜索与角色管理入口', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    usePermissionStore().setPermissions([FP.ROLE_ASSIGN, FP.USER_STATUS, FP.USER_TRANSFER])
    vi.mocked(listRoles).mockResolvedValue(roles)
    vi.mocked(listUserRoles).mockImplementation(async (userId: number) =>
      userId === 2 ? grants : [],
    )
    vi.mocked(listUsers).mockResolvedValue({
      total: 1,
      page: 1,
      pageSize: 20,
      list: [buildUser(2, '002', '张三')],
    })
  })

  it('列表展示每个用户的生效角色（排除已回收），并提供角色管理入口', async () => {
    const wrapper = mount(UserTableCard, {
      props: { orgId: null, reloadSignal: 0 },
      global: {
        plugins: [ElementPlus],
        directives: { perm: {} },
      },
    })
    await flushPromises()

    expect(wrapper.text()).toContain('角色')
    expect(wrapper.text()).toContain('教师')
    expect(wrapper.text()).not.toContain('测试角色')

    const manageRoleBtn = wrapper
      .findAll('button')
      .find((button) => button.text().trim() === '角色')
    expect(manageRoleBtn).toBeDefined()
    await manageRoleBtn?.trigger('click')

    expect(wrapper.emitted('manageRoles')?.[0]?.[0]).toMatchObject({ id: 2, userNo: '002' })
  })

  it('支持按账号/姓名关键字跨页搜索超过 100 条之后的用户', async () => {
    const page1 = Array.from({ length: 100 }, (_, i) =>
      buildUser(i + 1, `U${String(i + 1).padStart(4, '0')}`, `用户${i + 1}`),
    )
    const page2 = [buildUser(150, 'SG00019', '目标用户')]
    vi.mocked(listUsers).mockImplementation(async ({ page }) => {
      if (page === 1) return { total: 101, page: 1, pageSize: 100, list: page1 }
      return { total: 101, page: 2, pageSize: 100, list: page2 }
    })

    const wrapper = mount(UserTableCard, {
      props: { orgId: null, reloadSignal: 0 },
      global: {
        plugins: [ElementPlus],
        directives: { perm: {} },
      },
    })
    await flushPromises()

    await wrapper.get('[data-testid="user-keyword-input"]').setValue('SG00019')
    const queryBtn = wrapper
      .findAll('button')
      .find((button) => button.text().trim() === '查询')
    await queryBtn?.trigger('click')
    await flushPromises()

    expect(wrapper.text()).toContain('SG00019')
    expect(wrapper.text()).toContain('目标用户')
  })
})
