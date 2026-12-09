import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import ElementPlus from 'element-plus'
import GrantPage from '@/views/grant/GrantPage.vue'
import { grantRole, listRoles, listUserRoles, revokeRole } from '@/api/role.api'
import { getUser, listUsers } from '@/api/user.api'
import { refreshAccessRoutes } from '@/router/access'
import type { Role, UserRole } from '@/types/role.types'
import type { User } from '@/types/user.types'

vi.mock('@/api/role.api', () => ({
  grantRole: vi.fn(),
  listRoles: vi.fn(),
  listUserRoles: vi.fn(),
  revokeRole: vi.fn(),
}))

vi.mock('@/api/user.api', () => ({
  getUser: vi.fn(),
  listUsers: vi.fn(),
}))

vi.mock('@/router/access', () => ({
  refreshAccessRoutes: vi.fn(),
}))

function buildUser(id: number, userNo: string, realName: string): User {
  return {
    id,
    userNo,
    realName,
    orgId: 1,
    accountStatus: 'NORMAL',
    isDeleted: 0,
    createdAt: '2026-11-22T10:00:00',
    updatedAt: '2026-11-22T10:00:00',
  }
}

const sampleRole: Role = {
  id: 10,
  roleCode: 'TEST_ROLE',
  roleName: '测试角色',
  roleType: 'FUNC',
  status: 'ACTIVE',
  isDeleted: 0,
  createdAt: '2026-11-22T10:00:00',
  updatedAt: '2026-11-22T10:00:00',
}

const sampleGrant: UserRole = {
  id: 88,
  userId: 150,
  roleId: 10,
  status: 'ACTIVE',
  grantReason: '专项测试',
  createdAt: '2026-11-22T10:00:00',
  updatedAt: '2026-11-22T10:00:00',
}

describe('FR-14 授权管理支持超过 100 条用户且回收精确查用户并即时刷新权限', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    const page1 = Array.from({ length: 100 }, (_, i) =>
      buildUser(i + 1, `U${i + 1}`, `用户${i + 1}`),
    )
    const page2 = [buildUser(150, 'SG00019', '第一百五十人')]
    vi.mocked(listUsers).mockImplementation(async ({ page }) => {
      if (page === 1) return { total: 101, page: 1, pageSize: 100, list: page1 }
      return { total: 101, page: 2, pageSize: 100, list: page2 }
    })
    vi.mocked(getUser).mockResolvedValue(buildUser(150, 'SG00019', '第一百五十人'))
    vi.mocked(listRoles).mockResolvedValue([sampleRole])
    vi.mocked(listUserRoles).mockResolvedValue([sampleGrant])
    vi.mocked(grantRole).mockResolvedValue(sampleGrant)
    vi.mocked(revokeRole).mockResolvedValue()
    vi.mocked(refreshAccessRoutes).mockResolvedValue(true)
  })

  it('授权表单加载全部页用户，回收角色时通过 getUser 精确查询并刷新权限', async () => {
    const wrapper = mount(GrantPage, {
      global: {
        plugins: [ElementPlus],
        directives: { perm: {} },
      },
    })
    await flushPromises()

    // 确认已翻页拉取超过 100 条用户
    expect(listUsers).toHaveBeenCalledWith(expect.objectContaining({ page: 2, size: 100 }))

    // 选中第 150 号用户
    const formCard = wrapper.findComponent({ name: 'GrantFormCard' })
    formCard.vm.$emit('userChange', 150)
    await flushPromises()

    expect(listUserRoles).toHaveBeenCalledWith(150)

    vi.mocked(listUsers).mockClear()
    const revokeBtn = wrapper
      .findAll('button')
      .find((button) => button.text().includes('回收'))
    expect(revokeBtn).toBeDefined()
    await revokeBtn?.trigger('click')
    await flushPromises()

    // 回收弹窗解析用户名应走 getUser(150)，而非拉取 listUsers({ page: 1, size: 100 })
    expect(getUser).toHaveBeenCalledWith(150)
    expect(listUsers).not.toHaveBeenCalled()

    const revokeDialog = wrapper.findComponent({ name: 'RevokeDialog' })
    revokeDialog.vm.$emit('confirm')
    await flushPromises()

    expect(revokeRole).toHaveBeenCalledWith(150, 10)
    expect(refreshAccessRoutes).toHaveBeenCalledWith(true)
  })
})
