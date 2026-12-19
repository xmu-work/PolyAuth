<script setup lang="ts">
import {
  computed,
  onBeforeUnmount,
  onMounted,
  ref,
  useTemplateRef,
  watch,
  type CSSProperties,
} from 'vue'

const props = defineProps<{
  panelId: string
  label: string
  selected: boolean
  maximized: boolean
  zoom: number
}>()

const emit = defineEmits<{
  select: [panelId: string]
}>()

const region = useTemplateRef<HTMLElement>('region')
const maximizedBounds = ref({
  top: 0,
  left: 0,
  width: 0,
  height: 0,
})
let observedStage: HTMLElement | null = null
let resizeObserver: ResizeObserver | null = null

const regionStyle = computed<CSSProperties>(() => ({
  '--workspace-region-zoom': String(props.zoom),
  ...(props.maximized
    ? {
        position: 'fixed',
        top: `${maximizedBounds.value.top}px`,
        left: `${maximizedBounds.value.left}px`,
        width: `${maximizedBounds.value.width}px`,
        height: `${maximizedBounds.value.height}px`,
      }
    : {}),
}))

function updateMaximizedBounds(): void {
  if (!props.maximized) {
    stopObservingStage()
    return
  }
  const stage = region.value?.closest<HTMLElement>('.workspace-stage')
  if (!stage) {
    return
  }
  if (observedStage !== stage) {
    stopObservingStage()
    observedStage = stage
    if (typeof ResizeObserver !== 'undefined') {
      resizeObserver = new ResizeObserver(updateMaximizedBounds)
      resizeObserver.observe(stage)
    }
  }
  const bounds = stage.getBoundingClientRect()
  maximizedBounds.value = {
    top: bounds.top,
    left: bounds.left,
    width: bounds.width,
    height: bounds.height,
  }
}

function stopObservingStage(): void {
  resizeObserver?.disconnect()
  resizeObserver = null
  observedStage = null
}

watch(
  () => props.maximized,
  () => void updateMaximizedBounds(),
  { flush: 'post' },
)

onMounted(() => {
  updateMaximizedBounds()
  window.addEventListener('resize', updateMaximizedBounds)
})

onBeforeUnmount(() => {
  stopObservingStage()
  window.removeEventListener('resize', updateMaximizedBounds)
})
</script>

<template>
  <article
    ref="region"
    class="workspace-region"
    :class="{ 'is-selected': selected, 'is-maximized': maximized }"
    :style="regionStyle"
    :data-workspace-region="panelId"
    :aria-label="`${label}，点击选中`"
    @click="emit('select', panelId)"
    @focusin="emit('select', panelId)"
  >
    <div class="workspace-region__scroll">
      <div class="workspace-region__content">
        <slot />
      </div>
    </div>
  </article>
</template>

<style scoped>
.workspace-region {
  position: relative;
  width: 100%;
  height: 100%;
  min-width: 0;
  min-height: 0;
  overflow: hidden;
  border-radius: var(--radius-xl);
  outline: var(--border-width-base) solid transparent;
  outline-offset: calc(var(--border-width-base) * -1);
  transition:
    outline-color 0.15s ease,
    box-shadow 0.15s ease;
}

.workspace-region.is-selected {
  outline: var(--focus-ring-width) solid var(--color-primary-light-5);
  outline-offset: calc(var(--focus-ring-width) * -1);
  box-shadow: var(--shadow-popover);
}

.workspace-region.is-maximized {
  z-index: var(--z-workspace-maximized);
  background: var(--color-bg-page);
  box-shadow: var(--shadow-popover);
}

.workspace-region__scroll {
  width: 100%;
  height: 100%;
  min-width: 0;
  min-height: 0;
  overflow: auto;
  border-radius: inherit;
  scrollbar-color: var(--color-border-base) transparent;
  scrollbar-width: thin;
}

.workspace-region__content {
  width: 100%;
  height: 100%;
  min-width: 0;
  min-height: 0;
  zoom: var(--workspace-region-zoom, 1);
}

.workspace-region__content > :deep(*) {
  width: 100%;
  height: 100%;
  min-width: 0;
  min-height: 0;
}
</style>
