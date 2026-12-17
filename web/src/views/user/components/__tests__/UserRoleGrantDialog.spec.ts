import { flushPromises, mount, type VueWrapper } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import ElementPlus, { ElMessageBox } from 'element-plus'
import UserRoleGrantDialog from '@/views/user/components/UserRoleGrantDialog.vue'
import { grantRole, listRoles, listUserRoles, revokeRole } from '@/api/role.api'
import { refreshAccessRoutes } from '@/router/access'
import { ADMIN_ACTION_PERMISSIONS as FP } from '@/constants/permissions'
import { usePermissionStore } from '@/stores/permission.store'
import type { Role, UserRole } from '@/types/role.types'
import type { User } from '@/types/user.types'

vi.mock('@/api/role.api', () => ({
  grantRole: vi.fn(),
  listRoles: vi.fn(),
  listUserRoles: vi.fn(),
  revokeRole: vi.fn(),
}))

vi.mock('@/router/access', () => ({
  refreshAccessRoutes: vi.fn(),
}))

const targetUser: User = {
  id: 4,
  userNo: '004',
  realName: '赵四',
  orgId: 2,
  accountStatus: 'NORMAL',
  isDeleted: 0,
  createdAt: '2026-11-22T10:00:00',
  updatedAt: '2026-11-22T10:00:00',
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
  {
    id: 12,
    roleName: '项目经理',
    roleType: 'FUNC',
    status: 'ACTIVE',
    isDeleted: 0,
    createdAt: '2026-11-22T10:00:00',
    updatedAt: '2026-11-22T10:00:00',
  },
]

const activeGrant: UserRole = {
  id: 101,
  userId: 4,
  roleId: 10,
  status: 'ACTIVE',
  grantReason: '初始角色',
  createdAt: '2026-11-22T10:00:00',
  updatedAt: '2026-11-22T10:00:00',
}

describe('FR-14 用户管理内直接授予与回收角色对话框', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    usePermissionStore().setPermissions([FP.ROLE_ASSIGN, FP.ROLE_REVOKE])
    vi.mocked(listRoles).mockResolvedValue(roles)
    vi.mocked(listUserRoles).mockResolvedValue([activeGrant])
    vi.mocked(grantRole).mockResolvedValue({ ...activeGrant, id: 102, roleId: 11 })
    vi.mocked(revokeRole).mockResolvedValue()
    vi.mocked(refreshAccessRoutes).mockResolvedValue(true)
    vi.spyOn(ElMessageBox, 'confirm').mockResolvedValue('confirm' as never)
  })

  it('打开弹窗展示当前用户角色，支持直接授予新角色与回收已有角色并刷新权限', async () => {
    const wrapper = mount(UserRoleGrantDialog, {
      props: {
        modelValue: true,
        user: targetUser,
      },
      global: {
        plugins: [ElementPlus],
        directives: { perm: {} },
      },
    })
    await flushPromises()

    expect(wrapper.text()).toContain('004')
    expect(wrapper.text()).toContain('教师')

    // 多选授予「测试角色」(11) 与「项目经理」(12)
    const roleSelect = wrapper.findComponent('[data-testid="grant-role-select"]') as VueWrapper
    roleSelect.vm.$emit('update:modelValue', [11, 12])
    await wrapper.get('[data-testid="grant-reason-input"]').setValue('项目联调授权')
    await wrapper.get('[data-testid="confirm-grant-role"]').trigger('click')
    await flushPromises()

    expect(grantRole).toHaveBeenCalledWith(
      expect.objectContaining({
        userId: 4,
        roleId: 11,
        grantReason: '项目联调授权',
      }),
    )
    expect(grantRole).toHaveBeenCalledWith(
      expect.objectContaining({
        userId: 4,
        roleId: 12,
        grantReason: '项目联调授权',
      }),
    )
    expect(refreshAccessRoutes).toHaveBeenCalledWith(true)
    expect(wrapper.emitted('changed')).toHaveLength(1)

    // 回收「教师」(10)
    await wrapper.get('[data-testid="revoke-role-10"]').trigger('click')
    await flushPromises()

    expect(revokeRole).toHaveBeenCalledWith(4, 10)
    expect(wrapper.emitted('changed')).toHaveLength(2)
  })
})
