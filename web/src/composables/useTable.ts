/* 文件说明：useTable组合式函数，封装该业务域可复用的状态与交互逻辑。 */

import { ref } from 'vue'
import { DEFAULT_PAGE_SIZE } from '@/constants'
import type { PageResult } from '@/types/common'

type QueryParams = Record<string, unknown>
type PageFetcher<T> = (params: QueryParams) => Promise<PageResult<T>>

/** 创建分页表格的响应式状态，并提供数据加载与重置能力。 */
export function useTable<T>(fetcher: PageFetcher<T>, initialQuery: QueryParams = {}) {
  // 保持 Ref 类型：模板自动解包 :data="rows"，脚本侧 rows.value 均可用
  const rows = ref<T[]>([])
  const total = ref(0)
  const page = ref(1)
  const size = ref(DEFAULT_PAGE_SIZE)
  const loading = ref(false)
  const error = ref<string | null>(null)
  let requestSequence = 0

  /** 按当前查询或分页条件加载数据，并同步加载与错误状态。 */
  async function load(nextPage = page.value, query: QueryParams = initialQuery) {
    const sequence = ++requestSequence
    loading.value = true
    error.value = null
    page.value = nextPage
    try {
      const result = await fetcher({ ...query, page: page.value, size: size.value })
      if (sequence !== requestSequence) {
        return
      }
      rows.value = result.list
      total.value = result.total
    } catch (caught) {
      if (sequence !== requestSequence) {
        return
      }
      rows.value = []
      total.value = 0
      error.value = caught instanceof Error ? caught.message : '数据加载失败'
    } finally {
      if (sequence === requestSequence) {
        loading.value = false
      }
    }
  }

  /** 重置当前模块的临时状态和校验结果。 */
  function reset() {
    requestSequence += 1
    rows.value = []
    total.value = 0
    page.value = 1
    loading.value = false
    error.value = null
  }

  return { rows, total, page, size, loading, error, load, reset }
}
