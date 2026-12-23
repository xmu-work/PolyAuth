/* 文件说明：useDict组合式函数，封装该业务域可复用的状态与交互逻辑。 */

import { storeToRefs } from 'pinia'
import { useDictStore } from '@/stores/dict.store'
import type { DictOption } from '@/types/common'

/** 封装 dictLabel 对应的辅助计算、转换或状态操作。 */
export function dictLabel(
  options: DictOption[],
  value: string | number | null | undefined,
): string {
  if (value === null || value === undefined) {
    return '—'
  }
  return options.find((option) => option.value === value)?.label ?? String(value)
}

/** 提供字典相关状态与操作。 */
export function useDict() {
  const store = useDictStore()
  return {
    ...storeToRefs(store),
    dictLabel,
  }
}
