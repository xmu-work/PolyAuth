<!-- 文件说明：组织页面组件，负责组织该模块的数据加载、状态管理和用户交互。 -->

<script setup lang="ts">
import { ref } from 'vue'
import OrgTreeCard from './components/OrgTreeCard.vue'
import OrgDetailCard from './components/OrgDetailCard.vue'
import OrgCreateDialog from './components/OrgCreateDialog.vue'
import ResizableSplit from '@/components/workspace/ResizableSplit.vue'
import WorkspaceRegion from '@/components/workspace/WorkspaceRegion.vue'
import type { Org } from '@/types/org.types'

/** 左树右详情的组织管理主页（契约 8.3）：本组件只负责布局与子组件协同 */
const selectedOrgId = ref<number | null>(null)
const selectedOrg = ref<Org | null>(null)
const createDialogVisible = ref(false)
const treeReloadSignal = ref(0)

/** 处理选择。 */
function handleSelect(orgId: number | null): void {
  selectedOrgId.value = orgId
  if (orgId === null) {
    selectedOrg.value = null
  }
}

/** 处理详情加载。 */
function handleDetailLoaded(org: Org): void {
  selectedOrg.value = org
}

/** 处理创建。 */
function handleCreate(parent: Org): void {
  selectedOrg.value = parent
  createDialogVisible.value = true
}

/** 处理创建。 */
function handleCreated(): void {
  treeReloadSignal.value += 1
}
</script>

<template>
  <!-- 纯布局容器（契约 9.1-1）：只负责 grid 划分与间距 -->
  <div class="organization-page">
    <div class="organization-page__stage workspace-stage">
      <ResizableSplit
        direction="horizontal"
        divider-label="调整组织列表宽度"
        :initial-size="360"
        :min-size="260"
        :min-other-size="360"
        :stack-at="1080"
        storage-key="organization"
      >
        <template #first>
          <WorkspaceRegion panel-id="org-tree" label="组织列表">
            <OrgTreeCard
              :reload-signal="treeReloadSignal"
              :selected-org-id="selectedOrgId"
              @select="handleSelect"
            />
          </WorkspaceRegion>
        </template>
        <template #second>
          <WorkspaceRegion panel-id="org-detail" label="组织详情">
            <OrgDetailCard
              :org-id="selectedOrgId"
              @create="handleCreate"
              @loaded="handleDetailLoaded"
            />
          </WorkspaceRegion>
        </template>
      </ResizableSplit>
    </div>
    <OrgCreateDialog
      v-model="createDialogVisible"
      :parent-org="selectedOrg"
      @success="handleCreated"
    />
  </div>
</template>

<style scoped>
.organization-page {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
  min-height: 0;
  overflow: hidden;
}

.organization-page__stage {
  position: relative;
  flex: 1;
  min-width: 0;
  min-height: 0;
}
</style>
