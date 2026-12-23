/* 文件说明：权限 Pinia 状态仓库，维护共享状态及可修改这些状态的操作。 */

import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { openApi } from '@/api'

/** 判断当前对象是否满足 hasSameIds 所描述的条件。 */
function hasSameIds(left: Set<number>, right: Set<number>): boolean {
  if (left.size !== right.size) {
    return false
  }
  return [...left].every((id) => right.has(id))
}

export const usePermissionStore = defineStore('permission', () => {
  const permissionIds = ref<Set<number>>(new Set())
  const loaded = ref(false)
  const loading = ref(false)
  const lastLoadedAt = ref<number | null>(null)

  const count = computed(() => permissionIds.value.size)

  /** 判断访问条件是否成立。 */
  function canAccess(permissionId?: number): boolean {
    return permissionId === undefined || permissionIds.value.has(permissionId)
  }

  /** 设置权限。 */
  function setPermissions(ids: Iterable<number>): boolean {
    const next = new Set(ids)
    const changed = !hasSameIds(permissionIds.value, next)
    permissionIds.value = next
    loaded.value = true
    lastLoadedAt.value = Date.now()
    return changed
  }

  /** 获取权限。 */
  async function fetchPermissions(userId: number, silent = false): Promise<boolean> {
    if (loading.value) {
      return false
    }
    loading.value = true
    try {
      return setPermissions(await openApi.getUserPermissionIds(userId, silent))
    } finally {
      loading.value = false
    }
  }

  /** 重置当前模块的临时状态和校验结果。 */
  function reset(): void {
    permissionIds.value = new Set()
    loaded.value = false
    loading.value = false
    lastLoadedAt.value = null
  }

  return {
    permissionIds,
    loaded,
    loading,
    lastLoadedAt,
    count,
    canAccess,
    setPermissions,
    fetchPermissions,
    reset,
  }
})
