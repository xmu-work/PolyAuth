<!-- 文件说明：WorkspaceRegion 组件，负责对应界面的展示、状态和用户交互。 -->

<script setup lang="ts">
/** 工作区区域容器：仅负责滚动与全高内容承载，不再提供缩放或单独展开。 */
defineProps<{
  panelId: string
  label: string
}>()
</script>

<template>
  <article
    class="workspace-region"
    :data-workspace-region="panelId"
    :aria-label="label"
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
}

.workspace-region__content > :deep(*) {
  width: 100%;
  height: 100%;
  min-width: 0;
  min-height: 0;
}
</style>
