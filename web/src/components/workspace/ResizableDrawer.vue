<!-- 文件说明：Resizable抽屉组件，负责展示详情并提供相关操作。 -->

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import {
  readWorkspaceValue,
  removeWorkspaceValue,
  writeWorkspaceValue,
} from '@/utils/workspaceStorage'

const props = withDefaults(
  defineProps<{
    title: string
    storageKey: string
    initialSize?: number
    minSize?: number
    maxSize?: number
  }>(),
  {
    initialSize: 620,
    minSize: 360,
    maxSize: 1000,
  },
)

const visible = defineModel<boolean>({ default: false })
const viewportWidth = ref(typeof window === 'undefined' ? 1280 : window.innerWidth)
const savedSize = readWorkspaceValue<number | null>(`${props.storageKey}.drawer.size`, null)
const size = ref(
  typeof savedSize === 'number' && Number.isFinite(savedSize) ? savedSize : props.initialSize,
)
const dragging = ref(false)
const handleZIndex = ref(2001)
const overlayClass = computed(
  () => `workspace-drawer-${props.storageKey.replaceAll(/[^a-zA-Z0-9_-]/g, '-')}`,
)
const maximumSize = computed(() =>
  Math.min(props.maxSize, Math.max(props.minSize, viewportWidth.value - 24)),
)
const drawerSize = computed(() => `${clampSize(size.value)}px`)

/** 将目标尺寸限制在组件允许的最小值与最大值之间。 */
function clampSize(value: number): number {
  return Math.round(Math.min(Math.max(value, props.minSize), maximumSize.value))
}

/** 应用经过约束计算后的尺寸。 */
function applySize(value: number, persist = false): void {
  size.value = clampSize(value)
  if (persist) {
    writeWorkspaceValue(`${props.storageKey}.drawer.size`, size.value)
  }
}

/** 重置当前状态并恢复初始值。 */
function resetSize(): void {
  removeWorkspaceValue(`${props.storageKey}.drawer.size`)
  applySize(props.initialSize)
}

/** 处理当前交互或业务事件并同步相关状态。 */
function handlePointerDown(event: PointerEvent): void {
  if (event.button !== 0) {
    return
  }
  event.preventDefault()
  const handle = event.currentTarget as HTMLElement
  const startCoordinate = event.clientX
  const startSize = size.value
  dragging.value = true
  handle.setPointerCapture?.(event.pointerId)

  /** 处理当前交互或业务事件并同步相关状态。 */
  const handlePointerMove = (moveEvent: PointerEvent): void => {
    applySize(startSize + startCoordinate - moveEvent.clientX)
  }

  /** 结束本次拖动并提交最终尺寸或位置。 */
  const finish = (): void => {
    dragging.value = false
    handle.releasePointerCapture?.(event.pointerId)
    handle.removeEventListener('pointermove', handlePointerMove)
    handle.removeEventListener('pointerup', finish)
    handle.removeEventListener('pointercancel', finish)
    applySize(size.value, true)
  }

  handle.addEventListener('pointermove', handlePointerMove)
  handle.addEventListener('pointerup', finish)
  handle.addEventListener('pointercancel', finish)
}

/** 处理当前交互或业务事件并同步相关状态。 */
function handleKeydown(event: KeyboardEvent): void {
  if (event.key !== 'ArrowLeft' && event.key !== 'ArrowRight') {
    return
  }
  event.preventDefault()
  const step = event.shiftKey ? 48 : 16
  applySize(size.value + (event.key === 'ArrowLeft' ? step : -step), true)
}

/** 修改目标对象并返回更新后的结果。 */
function updateViewportWidth(): void {
  viewportWidth.value = window.innerWidth
  applySize(size.value)
}

/** 同步目标数据并保持多处状态一致。 */
async function syncHandleLayer(): Promise<void> {
  if (!visible.value) {
    return
  }
  await nextTick()
  const overlay = document.querySelector<HTMLElement>(`.${overlayClass.value}`)
  const overlayZIndex = Number.parseInt(overlay?.style.zIndex ?? '', 10)
  if (Number.isFinite(overlayZIndex)) {
    handleZIndex.value = overlayZIndex + 1
  }
}

watch(visible, () => void syncHandleLayer(), { flush: 'post' })

onMounted(() => {
  updateViewportWidth()
  void syncHandleLayer()
  window.addEventListener('resize', updateViewportWidth)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', updateViewportWidth)
})
</script>

<template>
  <el-drawer
    v-model="visible"
    :title="title"
    :size="drawerSize"
    :modal-class="overlayClass"
    append-to-body
    destroy-on-close
  >
    <slot />
  </el-drawer>
  <div
    v-if="visible"
    class="resizable-drawer__handle"
    :class="{ 'is-dragging': dragging }"
    :style="{ right: drawerSize, zIndex: handleZIndex }"
    role="separator"
    tabindex="0"
    :aria-label="`调整${title}抽屉宽度`"
    aria-orientation="vertical"
    :aria-valuemin="minSize"
    :aria-valuemax="maximumSize"
    :aria-valuenow="size"
    title="向左或向右拖动调整抽屉宽度，双击还原"
    @pointerdown="handlePointerDown"
    @keydown="handleKeydown"
    @dblclick="resetSize"
  />
</template>

<style scoped>
.resizable-drawer__handle {
  position: fixed;
  top: var(--space-0);
  bottom: var(--space-0);
  z-index: var(--z-workspace-drawer-resizer);
  width: var(--layout-workspace-splitter-size);
  cursor: col-resize;
  outline: none;
  touch-action: none;
}

.resizable-drawer__handle::before {
  position: absolute;
  top: 50%;
  left: 50%;
  width: var(--layout-workspace-splitter-line);
  height: var(--layout-workspace-splitter-handle);
  border-radius: var(--radius-round);
  background: var(--color-border-base);
  content: '';
  opacity: 0;
  transform: translate(-50%, -50%);
  transition:
    opacity 0.15s ease,
    background 0.15s ease;
}

.resizable-drawer__handle:hover::before,
.resizable-drawer__handle:focus-visible::before,
.resizable-drawer__handle.is-dragging::before {
  background: var(--color-primary);
  opacity: 1;
}
</style>
