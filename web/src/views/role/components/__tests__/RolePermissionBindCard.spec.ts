/* 文件说明：自动化测试：验证RolePermissionBindCard模块的交互、分支和边界行为。 */

import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import ElementPlus from 'element-plus'
import RolePermissionBindCard from '@/views/role/components/RolePermissionBindCard.vue'
import { listRoles } from '@/api/role.api'
import {
  bindRolePermissions,
  getRolePermissions,
  listPermissions,
  listSystems,
  unbindRolePermissions,
} from '@/api/system.api'
import { refreshAccessRoutes } from '@/router/access'
import { ADMIN_ACTION_PERMISSIONS as FP } from '@/constants/permissions'
import { usePermissionStore } from '@/stores/permission.store'
import type { Role } from '@/types/role.types'
import type { Permission, RolePermission, System } from '@/types/system.types'

vi.mock('@/api/role.api', () => ({
  listRoles: vi.fn(),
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

const role: Role = {
  id: 12,
  roleName: '测试角色',
  roleType: 'FUNC',
  parentIds: [5],
  status: 'ACTIVE',
  isDeleted: 0,
  createdAt: '2026-11-22T10:00:00',
  updatedAt: '2026-11-22T10:00:00',
}

const parentRole: Role = {
  id: 5,
  roleName: '普通员工',
  roleType: 'FUNC',
  parentIds: [],
  status: 'ACTIVE',
  isDeleted: 0,
  createdAt: '2026-11-22T10:00:00',
  updatedAt: '2026-11-22T10:00:00',
}

const adminSystem: System = {
  id: 1,
  systemCode: 'ADMIN',
  systemName: '权限管理后台',
  status: 'ACTIVE',
  isDeleted: 0,
  createdAt: '2026-11-22T10:00:00',
  updatedAt: '2026-11-22T10:00:00',
}

const courseSystem: System = {
  id: 2,
  systemCode: 'COURSE',
  systemName: '课程项目管理系统',
  status: 'ACTIVE',
  isDeleted: 0,
  createdAt: '2026-11-22T10:00:00',
  updatedAt: '2026-11-22T10:00:00',
}

/** 封装与权限相关的辅助处理能力。 */
function permission(
  id: number,
  systemId: number,
  parentId: number | undefined,
  name: string,
  code: string,
  type: 'MENU' | 'BUTTON' = parentId === undefined ? 'MENU' : 'BUTTON',
): Permission {
  return {
    id,
    systemId,
    parentId,
    permissionCode: code,
    permissionName: name,
    permissionType: type,
    action: type === 'MENU' ? 'VIEW' : 'ALL',
    sortNo: id,
    status: 'ACTIVE',
    isDeleted: 0,
    createdAt: '2026-11-22T10:00:00',
    updatedAt: '2026-11-22T10:00:00',
  }
}

/** 封装与绑定关系相关的辅助处理能力。 */
function binding(permissionId: number, roleId = 12): RolePermission {
  return {
    id: permissionId,
    roleId,
    permissionId,
    allowedAction: 'ALL',
    createdAt: '2026-11-22T10:00:00',
  }
}

describe('FR-27 角色权限树形授予与查看', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    usePermissionStore().setPermissions([
      FP.ROLE_PERMISSION_BIND,
      FP.ROLE_PERMISSION_UNBIND,
    ])
    vi.mocked(refreshAccessRoutes).mockResolvedValue(true)
    vi.mocked(listSystems).mockResolvedValue([adminSystem, courseSystem])
    vi.mocked(listRoles).mockResolvedValue([role, parentRole])
    vi.mocked(listPermissions).mockImplementation(async (systemId: number) => {
      if (systemId === 1) {
        return [
          permission(10000, 1, undefined, '登录管理后台', 'ADMIN_LOGIN', 'MENU'),
          permission(10003, 1, undefined, '用户管理', 'MENU_USER', 'MENU'),
          permission(20002, 1, 10003, '新建用户', 'USER_CREATE', 'BUTTON'),
          permission(20004, 1, 10003, '变更账号状态', 'USER_STATUS', 'BUTTON'),
          permission(10009, 1, undefined, '数据查看', 'DATA_VIEW', 'BUTTON'),
        ]
      }
      return [
        permission(40000, 2, undefined, '登录课程系统', 'COURSE_LOGIN', 'MENU'),
        permission(40001, 2, undefined, '课程管理', 'MENU_COURSE', 'MENU'),
        permission(40002, 2, 40001, '新建课程', 'BTN_COURSE_CREATE', 'BUTTON'),
      ]
    })
    vi.mocked(getRolePermissions).mockImplementation(async (roleId: number) =>
      roleId === 5
        ? [binding(20002, 5), binding(10009, 5)]
        : [binding(10000, 12), binding(10003, 12), binding(10009, 12)],
    )
    vi.mocked(bindRolePermissions).mockResolvedValue()
    vi.mocked(unbindRolePermissions).mockResolvedValue()
  })

  it('按权限树展示直接与继承权限，不渲染操作码，且保留系统切换中文显示', async () => {
    const wrapper = mount(RolePermissionBindCard, {
      props: { roleId: 12 },
      global: {
        plugins: [ElementPlus],
        directives: { perm: {} },
      },
    })
    await flushPromises()

    expect(wrapper.text()).toContain('登录管理后台')
    expect(wrapper.text()).toContain('用户管理')
    expect(wrapper.text()).toContain('新建用户')
    expect(wrapper.text()).toContain('普通员工')
    expect(wrapper.text()).toContain('继承')
    expect(wrapper.text()).not.toContain('数据查看')
    expect(wrapper.text()).not.toContain('操作码')

    // 切换到课程系统后应正常展示课程系统的中文权限节点
    const select = wrapper.findComponent({ name: 'ElSelect' })
    select.vm.$emit('update:modelValue', 2)
    await flushPromises()

    expect(wrapper.text()).toContain('登录课程系统')
    expect(wrapper.text()).toContain('课程管理')
    expect(wrapper.text()).toContain('新建课程')
  })

  it('勾选子节点自动联动父菜单与系统登录权限，保存时自动提交绑定并即时刷新权限', async () => {
    const wrapper = mount(RolePermissionBindCard, {
      props: { roleId: 12 },
      global: {
        plugins: [ElementPlus],
        directives: { perm: {} },
      },
    })
    await flushPromises()

    // 切换到课程系统，直接勾选子节点「新建课程」(40002)
    const select = wrapper.findComponent({ name: 'ElSelect' })
    select.vm.$emit('update:modelValue', 2)
    await flushPromises()

    await wrapper.get('[data-testid="perm-checkbox-40002"] input').setValue(true)
    await flushPromises()

    await wrapper.get('[data-testid="save-role-permissions"]').trigger('click')
    await flushPromises()

    expect(bindRolePermissions).toHaveBeenCalledWith({
      roleId: 12,
      permissionIds: expect.arrayContaining([40000, 40001, 40002]),
      allowedAction: 'ALL',
    })
    expect(unbindRolePermissions).not.toHaveBeenCalled()
    expect(refreshAccessRoutes).toHaveBeenCalledWith(true)
  })

  it('取消登录权限时联动取消该系统所有可编辑权限并调用解绑接口', async () => {
    const wrapper = mount(RolePermissionBindCard, {
      props: { roleId: 12 },
      global: {
        plugins: [ElementPlus],
        directives: { perm: {} },
      },
    })
    await flushPromises()

    // 取消勾选管理后台登录权限(10000)，应联动取消直接绑定的用户管理(10003)
    await wrapper.get('[data-testid="perm-checkbox-10000"] input').setValue(false)
    await flushPromises()

    await wrapper.get('[data-testid="save-role-permissions"]').trigger('click')
    await flushPromises()

    expect(unbindRolePermissions).toHaveBeenCalledWith(
      12,
      expect.arrayContaining([10000, 10003]),
    )
    expect(refreshAccessRoutes).toHaveBeenCalledWith(true)
  })

  it('仅拥有查看能力无绑定/解绑权限时，不展示保存按钮', async () => {
    usePermissionStore().setPermissions([])
    const wrapper = mount(RolePermissionBindCard, {
      props: { roleId: 12 },
      global: {
        plugins: [ElementPlus],
        directives: { perm: {} },
      },
    })
    await flushPromises()

    expect(wrapper.find('[data-testid="save-role-permissions"]').exists()).toBe(false)
    expect(wrapper.text()).toContain('用户管理')
  })
})
