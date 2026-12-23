/* 文件说明：自动化测试：验证PermissionRegisterCard模块的交互、分支和边界行为。 */

import { flushPromises, mount, type VueWrapper } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import ElementPlus from 'element-plus'
import PermissionRegisterCard from '@/views/permission/components/PermissionRegisterCard.vue'
import { createPermission } from '@/api/system.api'
import type { Permission, System } from '@/types/system.types'

vi.mock('@/api/system.api', () => ({
  createPermission: vi.fn(),
}))

const adminSystem: System = {
  id: 1,
  systemCode: 'ADMIN',
  systemName: '管理后台',
  status: 'ACTIVE',
  isDeleted: 0,
  createdAt: '2026-11-22T10:00:00',
  updatedAt: '2026-11-22T10:00:00',
}

const courseSystem: System = {
  id: 2,
  systemCode: 'COURSE',
  systemName: '课程系统',
  status: 'ACTIVE',
  isDeleted: 0,
  createdAt: '2026-11-22T10:00:00',
  updatedAt: '2026-11-22T10:00:00',
}

const parentPermission: Permission = {
  id: 10003,
  systemId: 1,
  permissionCode: 'MENU_USER',
  permissionName: '用户管理',
  permissionType: 'MENU',
  action: 'VIEW',
  routePath: '/user',
  sortNo: 3,
  status: 'ACTIVE',
  isDeleted: 0,
  createdAt: '2026-11-22T10:00:00',
  updatedAt: '2026-11-22T10:00:00',
}

describe('FR-17 前端权限登记（去操作码与按钮父菜单约束）', () => {
  beforeEach(() => {
    vi.mocked(createPermission).mockReset()
    vi.mocked(createPermission).mockResolvedValue(parentPermission)
  })

  it('FR-17 表单不展示操作码，登记菜单自动传 VIEW，登记按钮必须选择父菜单且自动传 ALL', async () => {
    const wrapper = mount(PermissionRegisterCard, {
      props: {
        systems: [adminSystem, courseSystem],
        permissions: [parentPermission],
        selectedSystemId: 1,
      },
      global: {
        plugins: [ElementPlus],
        directives: { perm: {} },
      },
    })

    expect(wrapper.text()).not.toContain('操作码')
    expect(wrapper.find('[data-testid="action-select"]').exists()).toBe(false)

    // 切换到「按钮」类型但不选父菜单时，应被表单校验拦截
    const radioGroup = wrapper.findComponent({ name: 'ElRadioGroup' })
    radioGroup.vm.$emit('update:modelValue', 'BUTTON')
    await flushPromises()

    await wrapper.get('[data-testid="permission-code"]').setValue('BTN_USER_EXPORT')
    await wrapper.get('[data-testid="permission-name"]').setValue('导出用户')
    await wrapper.get('[data-testid="create-permission"]').trigger('click')
    await flushPromises()

    expect(createPermission).not.toHaveBeenCalled()

    // 选择父菜单「用户管理」(10003) 后可正常提交，action 自动为 ALL
    const parentSelect = wrapper.findComponent({ name: 'ElTreeSelect' })
    parentSelect.vm.$emit('update:modelValue', 10003)
    await flushPromises()

    await wrapper.get('[data-testid="create-permission"]').trigger('click')
    await flushPromises()

    expect(createPermission).toHaveBeenCalledWith({
      systemId: 1,
      parentId: 10003,
      permissionCode: 'BTN_USER_EXPORT',
      permissionName: '导出用户',
      permissionType: 'BUTTON',
      routePath: undefined,
      action: 'ALL',
      sortNo: undefined,
    })
  })

  it('FR-17 切换系统时自动清空之前选择的父权限', async () => {
    const wrapper = mount(PermissionRegisterCard, {
      props: {
        systems: [adminSystem, courseSystem],
        permissions: [parentPermission],
        selectedSystemId: 1,
      },
      global: {
        plugins: [ElementPlus],
        directives: { perm: {} },
      },
    })

    const parentSelect = wrapper.findComponent({ name: 'ElTreeSelect' }) as VueWrapper
    parentSelect.vm.$emit('update:modelValue', 10003)
    await flushPromises()

    await wrapper.setProps({ selectedSystemId: 2, permissions: [] })
    await flushPromises()

    await wrapper.get('[data-testid="permission-code"]').setValue('MENU_COURSE')
    await wrapper.get('[data-testid="permission-name"]').setValue('课程管理')
    await wrapper.get('[data-testid="route-path"]').setValue('/course')
    await wrapper.get('[data-testid="create-permission"]').trigger('click')
    await flushPromises()

    expect(createPermission).toHaveBeenCalledWith({
      systemId: 2,
      parentId: undefined,
      permissionCode: 'MENU_COURSE',
      permissionName: '课程管理',
      permissionType: 'MENU',
      routePath: '/course',
      action: 'VIEW',
      sortNo: undefined,
    })
  })
})
