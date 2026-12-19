<script setup lang="ts">
import { FullScreen, RefreshLeft, RefreshRight, ZoomIn, ZoomOut } from '@element-plus/icons-vue'

defineProps<{
  selectedLabel: string
  zoom: number
  maximized: boolean
}>()

defineEmits<{
  zoomOut: []
  zoomIn: []
  resetSelected: []
  toggleMaximize: []
  resetAll: []
}>()
</script>

<template>
  <div class="workspace-toolbar" role="toolbar" aria-label="所选区域显示控制">
    <div class="workspace-toolbar__selection">
      <span class="workspace-toolbar__dot" />
      <span>当前区域</span>
      <strong title="当前选中的工作区">{{ selectedLabel }}</strong>
    </div>
    <span class="workspace-toolbar__divider" />
    <span class="workspace-toolbar__label">内容显示</span>
    <div class="workspace-toolbar__zoom" aria-label="所选区域显示比例">
      <button type="button" aria-label="缩小所选区域" title="缩小 5%" @click="$emit('zoomOut')">
        <ZoomOut class="workspace-toolbar__icon" />
      </button>
      <span>{{ Math.round(zoom * 100) }}%</span>
      <button type="button" aria-label="放大所选区域" title="放大 5%" @click="$emit('zoomIn')">
        <ZoomIn class="workspace-toolbar__icon" />
      </button>
    </div>
    <button class="workspace-toolbar__button" type="button" @click="$emit('resetSelected')">
      <RefreshLeft class="workspace-toolbar__icon" />
      还原此区域
    </button>
    <button
      class="workspace-toolbar__button workspace-toolbar__button--primary"
      type="button"
      :aria-label="maximized ? '还原所选区域' : '单独展开所选区域'"
      @click="$emit('toggleMaximize')"
    >
      <FullScreen class="workspace-toolbar__icon" />
      {{ maximized ? '还原到并排视图' : '单独展开' }}
    </button>
    <span class="workspace-toolbar__spacer" />
    <button class="workspace-toolbar__button" type="button" @click="$emit('resetAll')">
      <RefreshRight class="workspace-toolbar__icon" />
      还原全部区域
    </button>
  </div>
</template>

<style scoped>
.workspace-toolbar {
  display: flex;
  flex: 0 0 auto;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
  min-height: var(--layout-workspace-toolbar-height);
  padding: var(--space-1) var(--space-2) var(--space-1) var(--space-3);
  border: var(--border-width-base) solid var(--color-border-light);
  border-radius: var(--radius-lg);
  background: var(--color-bg-card);
  box-shadow: var(--shadow-card);
}

.workspace-toolbar__selection,
.workspace-toolbar__zoom,
.workspace-toolbar__button {
  display: inline-flex;
  align-items: center;
}

.workspace-toolbar__icon {
  width: 1em;
  height: 1em;
}

.workspace-toolbar__selection {
  gap: var(--space-2);
  min-width: 0;
  color: var(--color-text-secondary);
  font-size: var(--font-size-xs);
}

.workspace-toolbar__selection strong {
  max-width: 9em;
  overflow: hidden;
  color: var(--color-text-primary);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.workspace-toolbar__dot {
  width: var(--space-2);
  height: var(--space-2);
  border-radius: var(--radius-round);
  background: var(--color-primary);
  box-shadow: 0 0 0 var(--space-1) var(--color-primary-light-9);
}

.workspace-toolbar__divider {
  width: var(--border-width-base);
  height: var(--space-5);
  background: var(--color-border-light);
}

.workspace-toolbar__label {
  color: var(--color-text-secondary);
  font-size: var(--font-size-xs);
}

.workspace-toolbar__zoom {
  overflow: hidden;
  border: var(--border-width-base) solid var(--color-border-base);
  border-radius: var(--radius-md);
}

.workspace-toolbar__zoom button {
  display: grid;
  width: var(--space-8);
  height: var(--space-8);
  padding: 0;
  place-items: center;
  border: 0;
  color: var(--color-text-regular);
  background: var(--color-bg-card);
  cursor: pointer;
}

.workspace-toolbar__zoom button:hover,
.workspace-toolbar__button:hover {
  color: var(--color-primary);
  background: var(--color-primary-light-9);
}

.workspace-toolbar__button--primary {
  border-color: var(--color-primary-light-7);
  color: var(--color-primary-dark);
  background: var(--color-primary-light-9);
  font-weight: 600;
}

.workspace-toolbar__zoom span {
  min-width: 4em;
  color: var(--color-text-primary);
  font-size: var(--font-size-xs);
  font-variant-numeric: tabular-nums;
  text-align: center;
}

.workspace-toolbar__button {
  gap: var(--space-1);
  height: var(--space-8);
  padding: 0 var(--space-2);
  border: var(--border-width-base) solid var(--color-border-base);
  border-radius: var(--radius-md);
  color: var(--color-text-regular);
  background: var(--color-bg-card);
  cursor: pointer;
  font-size: var(--font-size-xs);
}

.workspace-toolbar__button:focus-visible,
.workspace-toolbar__zoom button:focus-visible {
  outline: var(--focus-ring-width) solid var(--color-primary-light-8);
  outline-offset: calc(var(--focus-ring-width) * -1);
}

.workspace-toolbar__spacer {
  flex: 1;
}

@media (width <= 720px) {
  .workspace-toolbar__spacer {
    display: none;
  }
}
</style>
