/* 文件说明：useUserOptions组合式函数，封装该业务域可复用的状态与交互逻辑。 */

import { listUsers } from '@/api/user.api'
import type { PageResult } from '@/types/common'
import type { User, UserListQuery } from '@/types/user.types'

const MAX_PAGE_SIZE = 100
const CONCURRENT_PAGES = 4
const MAX_SCAN_PAGES = 50

/** 封装 matchesKeyword 对应的辅助计算、转换或状态操作。 */
function matchesKeyword(user: User, keyword: string): boolean {
  const normalized = keyword.trim().toLowerCase()
  if (normalized === '') {
    return true
  }
  return (
    user.userNo.toLowerCase().includes(normalized)
    || user.realName.toLowerCase().includes(normalized)
    || String(user.id) === normalized
  )
}

/** 封装 dedupeUsers 对应的辅助计算、转换或状态操作。 */
function dedupeUsers(list: User[]): User[] {
  const seen = new Set<number>()
  const result: User[] = []
  for (const user of list) {
    if (!seen.has(user.id)) {
      seen.add(user.id)
      result.push(user)
    }
  }
  return result
}

/** 获取目标数据并返回给调用方。 */
async function fetchRemainingPages(
  firstPage: PageResult<User>,
  baseQuery: Omit<UserListQuery, 'page' | 'size'>,
): Promise<User[]> {
  const totalPages = Math.min(Math.ceil(firstPage.total / MAX_PAGE_SIZE), MAX_SCAN_PAGES)
  const collected: User[] = [...firstPage.list]
  if (totalPages <= 1) {
    return dedupeUsers(collected)
  }

  for (let start = 2; start <= totalPages; start += CONCURRENT_PAGES) {
    const end = Math.min(start + CONCURRENT_PAGES - 1, totalPages)
    const pageNumbers: number[] = []
    for (let page = start; page <= end; page += 1) {
      pageNumbers.push(page)
    }
    const pages = await Promise.all(
      pageNumbers.map((page) =>
        listUsers({
          ...baseQuery,
          page,
          size: MAX_PAGE_SIZE,
        }),
      ),
    )
    for (const pageResult of pages) {
      collected.push(...pageResult.list)
    }
  }

  return dedupeUsers(collected)
}

/**
 * 分页拉取全部用户选项（自动翻页，彻底消除只加载前 100 条用户的截断问题）。
 */
export async function fetchAllUsers(
  filters: Omit<UserListQuery, 'page' | 'size'> = {},
): Promise<User[]> {
  const firstPage = await listUsers({
    ...filters,
    page: 1,
    size: MAX_PAGE_SIZE,
  })
  return fetchRemainingPages(firstPage, filters)
}

/**
 * 支持关键字搜索的用户分页查询：
 * 1. 无关键字时直接走服务端分页；
 * 2. 有关键字时透传 keyword；若后端尚未实现 keyword 过滤（返回了不匹配记录），自动跨页扫描过滤兜底，确保第 100 条之后的用户也能精准搜到。
 */
export async function searchUsersPage(query: UserListQuery): Promise<PageResult<User>> {
  const page = query.page ?? 1
  const size = query.size ?? 20
  const keyword = query.keyword?.trim() ?? ''
  if (keyword === '') {
    return listUsers({
      page,
      size,
      orgId: query.orgId,
      accountStatus: query.accountStatus,
    })
  }

  const probe = await listUsers({
    page: 1,
    size: MAX_PAGE_SIZE,
    orgId: query.orgId,
    accountStatus: query.accountStatus,
    keyword,
  })

  const serverFiltered =
    probe.list.length === 0 || probe.list.every((user) => matchesKeyword(user, keyword))

  if (serverFiltered) {
    if (page === 1 && probe.list.length <= size && probe.total <= MAX_PAGE_SIZE) {
      return {
        total: probe.total,
        page,
        pageSize: size,
        list: probe.list.slice(0, size),
      }
    }
    return listUsers({
      page,
      size,
      orgId: query.orgId,
      accountStatus: query.accountStatus,
      keyword,
    })
  }

  const all = await fetchRemainingPages(probe, {
    orgId: query.orgId,
    accountStatus: query.accountStatus,
  })
  const matched = all.filter((user) => matchesKeyword(user, keyword))
  const start = (page - 1) * size
  return {
    total: matched.length,
    page,
    pageSize: size,
    list: matched.slice(start, start + size),
  }
}
