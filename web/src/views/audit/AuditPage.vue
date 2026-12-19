<script setup lang="ts">
import { ref } from 'vue'
import AuditTableCard from './components/AuditTableCard.vue'
import AuditDetailDrawer from './components/AuditDetailDrawer.vue'
import WorkspaceRegion from '@/components/workspace/WorkspaceRegion.vue'
import WorkspaceToolbar from '@/components/workspace/WorkspaceToolbar.vue'
import { useWorkspaceViewer } from '@/composables/useWorkspaceViewer'
import type { LogEntry } from '@/types/log.types'

/** 统一日志主页：普通操作和权限变更共用查询与详情。 */
const tableReloadSignal = ref(0)
const detailDrawerVisible = ref(false)
const detailLog = ref<LogEntry | null>(null)
const workspace = useWorkspaceViewer('audit.view', [{ id: 'audit-table', label: '操作日志' }])

function handleDetail(log: LogEntry): void {
  detailLog.value = log
  detailDrawerVisible.value = true
}
</script>

<template>
  <!-- 纯布局容器（契约 9.1-1）：只负责纵向排列与间距 -->
  <div class="audit-page">
    <WorkspaceToolbar
      :selected-label="workspace.selectedPanel.value.label"
      :zoom="workspace.selectedZoom.value"
      :maximized="workspace.isSelectedMaximized.value"
      @zoom-in="workspace.zoomIn"
      @zoom-out="workspace.zoomOut"
      @reset-selected="workspace.resetSelected"
      @toggle-maximize="workspace.toggleMaximize"
      @reset-all="workspace.resetAll"
    />
    <div class="audit-page__stage workspace-stage">
      <WorkspaceRegion
        panel-id="audit-table"
        label="操作日志"
        :selected="workspace.selectedPanelId.value === 'audit-table'"
        :maximized="workspace.maximizedPanelId.value === 'audit-table'"
        :zoom="workspace.zoomByPanel.value['audit-table']"
        @select="workspace.selectPanel"
      >
        <AuditTableCard :reload-signal="tableReloadSignal" @detail="handleDetail" />
      </WorkspaceRegion>
    </div>
    <AuditDetailDrawer v-model="detailDrawerVisible" :log="detailLog" />
  </div>
</template>

<style scoped>
.audit-page {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: var(--space-4);
  min-height: 0;
  overflow: hidden;
}

.audit-page__stage {
  position: relative;
  flex: 1;
  min-width: 0;
  min-height: 0;
}
</style>
