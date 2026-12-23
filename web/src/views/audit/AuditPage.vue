<!-- 文件说明：审计页面组件，负责组织该模块的数据加载、状态管理和用户交互。 -->

<script setup lang="ts">
import { ref } from 'vue'
import AuditTableCard from './components/AuditTableCard.vue'
import AuditDetailDrawer from './components/AuditDetailDrawer.vue'
import WorkspaceRegion from '@/components/workspace/WorkspaceRegion.vue'
import type { LogEntry } from '@/types/log.types'

/** 统一日志主页：普通操作和权限变更共用查询与详情。 */
const tableReloadSignal = ref(0)
const detailDrawerVisible = ref(false)
const detailLog = ref<LogEntry | null>(null)

/** 处理详情。 */
function handleDetail(log: LogEntry): void {
  detailLog.value = log
  detailDrawerVisible.value = true
}
</script>

<template>
  <!-- 纯布局容器（契约 9.1-1）：只负责纵向排列与间距 -->
  <div class="audit-page">
    <div class="audit-page__stage workspace-stage">
      <WorkspaceRegion panel-id="audit-table" label="操作日志">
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
