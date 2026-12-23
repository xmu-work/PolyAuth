/* 文件说明：自动化测试：验证PermissionTreeCard模块的交互、分支和边界行为。 */

import { describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import PermissionTreeCard from '@/views/permission/components/PermissionTreeCard.vue'
import type { Permission } from '@/types/system.types'

/** 封装与权限相关的辅助处理能力。 */
function permission(
  id: number,
  systemId: number,
  parentId: number | undefined,
  permissionName: string,
  permissionType: 'MENU' | 'BUTTON',
  code = `CODE_${id}`,
): Permission {
  return {
    id,
    systemId,
    parentId,
    permissionCode: code,
    permissionName,
    permissionType,
    action: permissionType === 'MENU' ? 'VIEW' : 'ALL',
    sortNo: id,
    status: 'ACTIVE',
    isDeleted: 0,
    createdAt: '2026-11-22T10:00:00',
    updatedAt: '2026-11-22T10:00:00',
  }
}

describe('FR-17 前端权限树管理', () => {
  it('FR-17 界面按层级展示权限、不渲染冗余操作码标签且可选择节点', async () => {
    const permissions = [
      permission(10003, 1, undefined, '用户管理', 'MENU', 'MENU_USER'),
      permission(20002, 1, 10003, '新建用户', 'BUTTON', 'USER_CREATE'),
    ]
    const wrapper = mount(PermissionTreeCard, {
      props: { systemId: 1, permissions },
      global: { plugins: [ElementPlus] },
    })

    expect(wrapper.text()).toContain('用户管理')
    expect(wrapper.get('[data-permission-id="10003"]').text()).not.toContain('查看')

    const expandButton = wrapper
      .findAll('button')
      .find((button) => button.text().includes('展开全部'))
    await expandButton?.trigger('click')
    await flushPromises()

    expect(wrapper.text()).toContain('新建用户')
    expect(wrapper.get('[data-permission-id="20002"]').text()).not.toContain('全部')

    await wrapper.get('[data-permission-id="20002"]').trigger('click')
    expect(wrapper.emitted('select')?.[0]).toEqual([20002])
  })

  it('FR-17 切换系统时自动重置搜索与过滤条件，确保新系统中文节点正常显示', async () => {
    const adminPerms = [
      permission(10003, 1, undefined, '用户管理', 'MENU', 'MENU_USER'),
    ]
    const coursePerms = [
      permission(40000, 2, undefined, '登录课程系统', 'MENU', 'COURSE_LOGIN'),
      permission(40001, 2, undefined, '课程管理', 'MENU', 'MENU_COURSE'),
    ]

    const wrapper = mount(PermissionTreeCard, {
      props: { systemId: 1, permissions: adminPerms },
      global: { plugins: [ElementPlus] },
    })

    // 在系统 1 中输入只匹配系统 1 的搜索关键字
    await wrapper.get('input[placeholder="搜索权限名称或编码"]').setValue('用户管理')
    await flushPromises()
    expect(wrapper.text()).toContain('用户管理')

    // 切换到系统 2 后应自动清空旧关键字，正常展示系统 2 的中文权限
    await wrapper.setProps({ systemId: 2, permissions: coursePerms })
    await flushPromises()

    expect(wrapper.text()).toContain('登录课程系统')
    expect(wrapper.text()).toContain('课程管理')
    expect(wrapper.text()).not.toContain('没有匹配的权限节点')
  })
})
