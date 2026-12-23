/* 文件说明：自动化测试：验证useUserOptions模块的交互、分支和边界行为。 */

import { beforeEach, describe, expect, it, vi } from 'vitest'
import { listUsers } from '@/api/user.api'
import { fetchAllUsers, searchUsersPage } from '@/composables/useUserOptions'
import type { User } from '@/types/user.types'

vi.mock('@/api/user.api', () => ({
  listUsers: vi.fn(),
}))

/** 构建用户。 */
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

describe('FR-06 消除 100 条用户加载上限与跨页搜索', () => {
  beforeEach(() => {
    vi.mocked(listUsers).mockReset()
  })

  it('fetchAllUsers 自动翻页加载超过 100 条的全部用户并按 ID 去重', async () => {
    const page1 = Array.from({ length: 100 }, (_, i) =>
      buildUser(i + 1, `U${String(i + 1).padStart(4, '0')}`, `用户${i + 1}`),
    )
    const page2 = Array.from({ length: 100 }, (_, i) =>
      buildUser(i + 101, `U${String(i + 101).padStart(4, '0')}`, `用户${i + 101}`),
    )
    const page3 = [buildUser(201, 'SG00019', '测试同学'), buildUser(202, '0000719', '七一九')]

    vi.mocked(listUsers).mockImplementation(async ({ page }) => {
      if (page === 1) return { total: 202, page: 1, pageSize: 100, list: page1 }
      if (page === 2) return { total: 202, page: 2, pageSize: 100, list: page2 }
      return { total: 202, page: 3, pageSize: 100, list: page3 }
    })

    const all = await fetchAllUsers()

    expect(all).toHaveLength(202)
    expect(all.find((u) => u.userNo === 'SG00019')?.id).toBe(201)
    expect(all.find((u) => u.userNo === '0000719')?.id).toBe(202)
    expect(listUsers).toHaveBeenCalledTimes(3)
  })

  it('后端尚未支持 keyword 时，searchUsersPage 自动跨页扫描并精准命中 100 条之后的用户', async () => {
    const page1 = Array.from({ length: 100 }, (_, i) =>
      buildUser(i + 1, `U${String(i + 1).padStart(4, '0')}`, `张${i + 1}`),
    )
    const page2 = [buildUser(150, 'SG00019', '李四'), buildUser(199, '0000999', '王九九')]

    vi.mocked(listUsers).mockImplementation(async ({ page }) => {
      if (page === 1) return { total: 102, page: 1, pageSize: 100, list: page1 }
      return { total: 102, page: 2, pageSize: 100, list: page2 }
    })

    const result = await searchUsersPage({ page: 1, size: 20, keyword: 'SG00019' })

    expect(result.total).toBe(1)
    expect(result.list.map((u) => u.userNo)).toEqual(['SG00019'])
  })

  it('后端已支持 keyword 服务端过滤时，searchUsersPage 直接复用服务端结果不额外翻页', async () => {
    const matched = [buildUser(150, 'SG00019', '李四')]
    vi.mocked(listUsers).mockResolvedValueOnce({
      total: 1,
      page: 1,
      pageSize: 20,
      list: matched,
    })

    const result = await searchUsersPage({ page: 1, size: 20, keyword: 'SG00019' })

    expect(result.total).toBe(1)
    expect(result.list).toEqual(matched)
    expect(listUsers).toHaveBeenCalledTimes(1)
  })
})
