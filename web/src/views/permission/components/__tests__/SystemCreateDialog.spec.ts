/* 文件说明：自动化测试：验证SystemCreateDialog模块的交互、分支和边界行为。 */

import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import ElementPlus from 'element-plus'
import SystemCreateDialog from '@/views/permission/components/SystemCreateDialog.vue'
import { createPermission, createSystem } from '@/api/system.api'
import type { Permission, System } from '@/types/system.types'

vi.mock('@/api/system.api', () => ({
  createPermission: vi.fn(),
  createSystem: vi.fn(),
}))

const createdSystem: System = {
  id: 9,
  systemCode: 'ERP',
  systemName: '企业资源系统',
  status: 'ACTIVE',
  isDeleted: 0,
  createdAt: '2026-11-22T10:00:00',
  updatedAt: '2026-11-22T10:00:00',
}

const createdLoginPerm: Permission = {
  id: 90000,
  systemId: 9,
  permissionCode: 'ERP_LOGIN',
  permissionName: '登录企业资源系统',
  permissionType: 'MENU',
  action: 'VIEW',
  sortNo: 0,
  status: 'ACTIVE',
  isDeleted: 0,
  createdAt: '2026-11-22T10:00:00',
  updatedAt: '2026-11-22T10:00:00',
}

describe('FR-16 登记系统自动创建系统登录权限', () => {
  beforeEach(() => {
    vi.mocked(createSystem).mockReset()
    vi.mocked(createPermission).mockReset()
    vi.mocked(createSystem).mockResolvedValue(createdSystem)
    vi.mocked(createPermission).mockResolvedValue(createdLoginPerm)
  })

  it('默认勾选自动创建登录权限时，登记系统后自动创建 <SYSTEM_CODE>_LOGIN 权限', async () => {
    const wrapper = mount(SystemCreateDialog, {
      props: { modelValue: true },
      global: {
        plugins: [ElementPlus],
      },
    })
    await flushPromises()

    await wrapper.get('input[placeholder*="ERP"]').setValue('ERP')
    await wrapper.get('input[placeholder*="企业资源计划系统"]').setValue('企业资源系统')
    const submitBtn = wrapper
      .findAll('button')
      .find((button) => button.text().trim() === '登记')
    await submitBtn?.trigger('click')
    await flushPromises()

    expect(createSystem).toHaveBeenCalledWith({
      systemCode: 'ERP',
      systemName: '企业资源系统',
      description: undefined,
    })
    expect(createPermission).toHaveBeenCalledWith({
      systemId: 9,
      permissionCode: 'ERP_LOGIN',
      permissionName: '登录企业资源系统',
      permissionType: 'MENU',
      action: 'VIEW',
      sortNo: 0,
    })
    expect(wrapper.emitted('success')?.[0]?.[0]).toEqual(createdSystem)
  })

  it('取消勾选自动创建登录权限时，仅创建系统不额外创建权限', async () => {
    const wrapper = mount(SystemCreateDialog, {
      props: { modelValue: true },
      global: {
        plugins: [ElementPlus],
      },
    })
    await flushPromises()

    await wrapper.get('[data-testid="auto-create-login-perm"] input').setValue(false)
    await wrapper.get('input[placeholder*="ERP"]').setValue('ERP')
    await wrapper.get('input[placeholder*="企业资源计划系统"]').setValue('企业资源系统')
    const submitBtn = wrapper
      .findAll('button')
      .find((button) => button.text().trim() === '登记')
    await submitBtn?.trigger('click')
    await flushPromises()

    expect(createSystem).toHaveBeenCalledTimes(1)
    expect(createPermission).not.toHaveBeenCalled()
    expect(wrapper.emitted('success')?.[0]?.[0]).toEqual(createdSystem)
  })
})
