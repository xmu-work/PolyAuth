<!-- 文件说明：ResizableSplit 组件，负责对应界面的展示、状态和用户交互。 -->

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, useTemplateRef } from 'vue'
import {
  readWorkspaceValue,
  removeWorkspaceValue,
  writeWorkspaceValue,
} from '@/utils/workspaceStorage'

type SplitDirection = 'horizontal' | 'vertical'

const props = withDefaults(
  defineProps<{
    direction?: SplitDirection
    storageKey: string
    initialSize: number
    minSize: number
    minOtherSize: number
    dividerLabel: string
    stackAt?: 820 | 1080 | 1180
  }>(),
  {
    direction: 'horizontal',
    stackAt: undefined,
  },
)

const emit = defineEmits<{
  resize: [size: number]
}>()

const container = useTemplateRef<HTMLElement>('container')
const divider = useTemplateRef<HTMLElement>('divider')
const size = ref(clampSize(props.initialSize, props.minSize, Number.MAX_SAFE_INTEGER))
const maxSize = ref(Number.MAX_SAFE_INTEGER)
const dragging = ref(false)

const splitStorageKey = computed(() => `${props.storageKey}.split`)
const directionClass = computed(() =>
  props.direction === 'horizontal' ? 'split--horizontal' : 'split--vertical',
)
const stackClass = computed(() => (props.stackAt ? `split--stack-${props.stackAt}` : ''))
const layoutStyle = computed(() => {
  const tracks = `${size.value}px var(--layout-workspace-splitter-size) minmax(0, 1fr)`
  return props.direction === 'horizontal'
    ? { gridTemplateColumns: tracks }
    : { gridTemplateRows: tracks }
})

/** 将目标尺寸限制在组件允许的最小值与最大值之间。 */
function clampSize(value: number, minimum: number, maximum: number): number {
  return Math.min(Math.max(value, minimum), maximum)
}

/** 读取拖动容器的可用长度并扣除边界占位。 */
function getContainerLength(): number {
  const element = container.value
  if (!element) {
    return 0
  }
  const rect = element.getBoundingClientRect()
  return props.direction === 'horizontal' ? rect.width : rect.height
}

/** 应用经过约束计算后的尺寸。 */
function applySize(value: number, persist = false): void {
  const available = getContainerLength()
  const availableMaximum =
    available > 0
      ? Math.max(props.minSize, available - props.minOtherSize)
      : Number.MAX_SAFE_INTEGER
  maxSize.value = availableMaximum
  size.value = Math.round(clampSize(value, props.minSize, availableMaximum))
  emit('resize', size.value)
  if (persist) {
    writeWorkspaceValue(splitStorageKey.value, size.value)
  }
}

/** 把拖动位置限制在当前容器边界内。 */
function clampToContainer(): void {
  applySize(size.value)
}

/** 重置当前状态并恢复初始值。 */
function resetSize(): void {
  removeWorkspaceValue(splitStorageKey.value)
  applySize(props.initialSize, false)
}

/** 处理当前交互或业务事件并同步相关状态。 */
function handlePointerDown(event: PointerEvent): void {
  if (event.button !== 0) {
    return
  }
  event.preventDefault()
  const element = divider.value
  if (!element) {
    return
  }

  dragging.value = true
  element.setPointerCapture?.(event.pointerId)
  const startCoordinate = props.direction === 'horizontal' ? event.clientX : event.clientY
  const startSize = size.value

  /** 处理当前交互或业务事件并同步相关状态。 */
  const handlePointerMove = (moveEvent: PointerEvent): void => {
    const coordinate = props.direction === 'horizontal' ? moveEvent.clientX : moveEvent.clientY
    applySize(startSize + coordinate - startCoordinate)
  }

  /** 结束本次拖动并提交最终尺寸或位置。 */
  const finish = (): void => {
    dragging.value = false
    element.releasePointerCapture?.(event.pointerId)
    element.removeEventListener('pointermove', handlePointerMove)
    element.removeEventListener('pointerup', finish)
    element.removeEventListener('pointercancel', finish)
    applySize(size.value, true)
  }

  element.addEventListener('pointermove', handlePointerMove)
  element.addEventListener('pointerup', finish)
  element.addEventListener('pointercancel', finish)
}

/** 处理当前交互或业务事件并同步相关状态。 */
function handleKeydown(event: KeyboardEvent): void {
  const decreaseKey = props.direction === 'horizontal' ? 'ArrowLeft' : 'ArrowUp'
  const increaseKey = props.direction === 'horizontal' ? 'ArrowRight' : 'ArrowDown'
  if (event.key !== decreaseKey && event.key !== increaseKey) {
    return
  }
  event.preventDefault()
  const step = event.shiftKey ? 32 : 12
  applySize(size.value + (event.key === increaseKey ? step : -step), true)
}

onMounted(() => {
  const saved = readWorkspaceValue<number | null>(splitStorageKey.value, null)
  if (typeof saved === 'number' && Number.isFinite(saved)) {
    size.value = saved
  }
  clampToContainer()
  window.addEventListener('resize', clampToContainer)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', clampToContainer)
})

defineExpose({ resetSize })
</script>

<template>
  <div ref="container" class="split" :class="[directionClass, stackClass]" :style="layoutStyle">
    <div class="split__pane">
      <slot name="first" />
    </div>
    <div
      ref="divider"
      class="split__divider"
      :class="{ 'is-dragging': dragging }"
      role="separator"
      tabindex="0"
      :aria-label="dividerLabel"
      :aria-orientation="direction === 'horizontal' ? 'vertical' : 'horizontal'"
      :aria-valuemin="minSize"
      :aria-valuemax="maxSize"
      :aria-valuenow="size"
      :title="direction === 'horizontal' ? '左右拖动调整宽度' : '上下拖动调整高度'"
      @pointerdown="handlePointerDown"
      @keydown="handleKeydown"
      @dblclick="resetSize"
    />
    <div class="split__pane">
      <slot name="second" />
    </div>
  </div>
</template>

<style scoped>
.split {
  display: grid;
  width: 100%;
  height: 100%;
  min-width: 0;
  min-height: 0;
  overflow: hidden;
}

.split__pane {
  display: flex;
  min-width: 0;
  min-height: 0;
  overflow: hidden;
}

.split__pane > :deep(*) {
  flex: 1;
  min-width: 0;
  min-height: 0;
}

.split__divider {
  position: relative;
  z-index: var(--z-workspace-splitter);
  display: grid;
  min-width: 0;
  min-height: 0;
  place-items: center;
  touch-action: none;
  cursor: col-resize;
  outline: none;
  user-select: none;
}

.split__divider::before {
  width: var(--layout-workspace-splitter-line);
  height: var(--layout-workspace-splitter-handle);
  border-radius: var(--radius-round);
  background: var(--color-border-base);
  content: '';
  transition:
    width 0.15s ease,
    height 0.15s ease,
    background 0.15s ease;
}

.split__divider:hover::before,
.split__divider:focus-visible::before,
.split__divider.is-dragging::before {
  background: var(--color-primary);
}

.split__divider:focus-visible {
  box-shadow: 0 0 0 var(--focus-ring-width) var(--color-primary-light-8);
}

.split--vertical .split__divider {
  cursor: row-resize;
}

.split--vertical .split__divider::before {
  width: var(--layout-workspace-splitter-handle);
  height: var(--layout-workspace-splitter-line);
}

@media (width <= 1180px) {
  .split--stack-1180 {
    display: flex;
    flex-direction: column;
  }

  .split--stack-1180 > .split__divider {
    display: none;
  }

  .split--stack-1180 > .split__pane {
    flex: 1;
    min-height: var(--layout-workspace-region-min-height);
  }
}

@media (width <= 1080px) {
  .split--stack-1080 {
    display: flex;
    flex-direction: column;
  }

  .split--stack-1080 > .split__divider {
    display: none;
  }

  .split--stack-1080 > .split__pane {
    flex: 1;
    min-height: var(--layout-workspace-region-min-height);
  }
}

@media (width <= 820px) {
  .split--stack-820 {
    display: flex;
    flex-direction: column;
  }

  .split--stack-820 > .split__divider {
    display: none;
  }

  .split--stack-820 > .split__pane {
    flex: 1;
    min-height: var(--layout-workspace-region-min-height);
  }
}
</style>
