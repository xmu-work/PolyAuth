<script setup lang="ts">
import { ref } from 'vue'
import RoleListCard from './components/RoleListCard.vue'
import RoleDetailCard from './components/RoleDetailCard.vue'
import RoleCreateDialog from './components/RoleCreateDialog.vue'
import RoleConstraintCard from './components/RoleConstraintCard.vue'
import RoleGovernanceCard from './components/RoleGovernanceCard.vue'
import RoleMembersCard from './components/RoleMembersCard.vue'
import RolePermissionBindCard from './components/RolePermissionBindCard.vue'
import ResizableSplit from '@/components/workspace/ResizableSplit.vue'
import WorkspaceRegion from '@/components/workspace/WorkspaceRegion.vue'
import WorkspaceToolbar from '@/components/workspace/WorkspaceToolbar.vue'
import { useWorkspaceViewer } from '@/composables/useWorkspaceViewer'

/** 角色管理：列表页 → 详情页；详情页直接以标签页展示角色权限、成员与治理配置。 */
type RolePanel = 'permissions' | 'members' | 'governance' | 'constraints'

const mode = ref<'list' | 'detail'>('list')
const selectedRoleId = ref<number | null>(null)
const activePanel = ref<RolePanel>('permissions')
const listReloadSignal = ref(0)
const detailReloadSignal = ref(0)
const createDialogVisible = ref(false)
const split = ref<{ resetSize: () => void } | null>(null)
const listWorkspace = useWorkspaceViewer('role.list.view', [
  { id: 'role-list', label: '角色列表' },
])
const workspace = useWorkspaceViewer('role.detail.view', [
  { id: 'role-detail', label: '角色概览' },
  { id: 'role-config', label: '角色配置' },
])

function handleDetail(roleId: number): void {
  selectedRoleId.value = roleId
  activePanel.value = 'permissions'
  mode.value = 'detail'
}

function handleBack(): void {
  mode.value = 'list'
  selectedRoleId.value = null
  activePanel.value = 'permissions'
  listReloadSignal.value += 1
}

function handleRoleCreated(): void {
  listReloadSignal.value += 1
  detailReloadSignal.value += 1
}

function resetWorkspace(): void {
  workspace.resetAll()
  split.value?.resetSize()
}
</script>

<template>
  <div class="role-page">
    <template v-if="mode === 'list'">
      <WorkspaceToolbar
        :selected-label="listWorkspace.selectedPanel.value.label"
        :zoom="listWorkspace.selectedZoom.value"
        :maximized="listWorkspace.isSelectedMaximized.value"
        @zoom-in="listWorkspace.zoomIn"
        @zoom-out="listWorkspace.zoomOut"
        @reset-selected="listWorkspace.resetSelected"
        @toggle-maximize="listWorkspace.toggleMaximize"
        @reset-all="listWorkspace.resetAll"
      />
      <div class="role-page__stage workspace-stage">
        <WorkspaceRegion
          panel-id="role-list"
          label="角色列表"
          :selected="listWorkspace.selectedPanelId.value === 'role-list'"
          :maximized="listWorkspace.maximizedPanelId.value === 'role-list'"
          :zoom="listWorkspace.zoomByPanel.value['role-list']"
          @select="listWorkspace.selectPanel"
        >
          <RoleListCard
            :reload-signal="listReloadSignal"
            @detail="handleDetail"
            @create="createDialogVisible = true"
          />
        </WorkspaceRegion>
      </div>
    </template>

    <template v-else>
      <el-page-header class="role-page__header" title="返回角色列表" @back="handleBack">
        <template #content>
          <span class="role-page__header-title">角色详情</span>
        </template>
      </el-page-header>

      <WorkspaceToolbar
        :selected-label="workspace.selectedPanel.value.label"
        :zoom="workspace.selectedZoom.value"
        :maximized="workspace.isSelectedMaximized.value"
        @zoom-in="workspace.zoomIn"
        @zoom-out="workspace.zoomOut"
        @reset-selected="workspace.resetSelected"
        @toggle-maximize="workspace.toggleMaximize"
        @reset-all="resetWorkspace"
      />

      <div class="role-page__stage workspace-stage">
        <ResizableSplit
          ref="split"
          direction="vertical"
          divider-label="调整角色概览高度"
          :initial-size="210"
          :min-size="150"
          :min-other-size="260"
          :stack-at="820"
          storage-key="role.detail"
        >
          <template #first>
            <WorkspaceRegion
              panel-id="role-detail"
              label="角色概览"
              :selected="workspace.selectedPanelId.value === 'role-detail'"
              :maximized="workspace.maximizedPanelId.value === 'role-detail'"
              :zoom="workspace.zoomByPanel.value['role-detail']"
              @select="workspace.selectPanel"
            >
              <RoleDetailCard :role-id="selectedRoleId" :reload-signal="detailReloadSignal" />
            </WorkspaceRegion>
          </template>
          <template #second>
            <WorkspaceRegion
              panel-id="role-config"
              label="角色配置"
              :selected="workspace.selectedPanelId.value === 'role-config'"
              :maximized="workspace.maximizedPanelId.value === 'role-config'"
              :zoom="workspace.zoomByPanel.value['role-config']"
              @select="workspace.selectPanel"
            >
              <el-tabs v-model="activePanel" class="role-page__tabs">
                <el-tab-pane label="角色权限" name="permissions">
                  <RolePermissionBindCard
                    v-if="activePanel === 'permissions'"
                    :role-id="selectedRoleId"
                  />
                </el-tab-pane>
                <el-tab-pane label="角色成员" name="members">
                  <RoleMembersCard
                    v-if="activePanel === 'members'"
                    :role-id="selectedRoleId"
                    :reload-signal="listReloadSignal"
                  />
                </el-tab-pane>
                <el-tab-pane label="继承、启停与互斥" name="governance">
                  <RoleGovernanceCard
                    v-if="activePanel === 'governance'"
                    :role-id="selectedRoleId"
                    @updated="handleRoleCreated"
                  />
                </el-tab-pane>
                <el-tab-pane label="RBAC2 关系约束" name="constraints">
                  <RoleConstraintCard
                    v-if="activePanel === 'constraints'"
                    :role-id="selectedRoleId"
                    @updated="handleRoleCreated"
                  />
                </el-tab-pane>
              </el-tabs>
            </WorkspaceRegion>
          </template>
        </ResizableSplit>
      </div>
    </template>

    <RoleCreateDialog v-model="createDialogVisible" @success="handleRoleCreated" />
  </div>
</template>

<style scoped>
.role-page {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: var(--space-4);
  width: 100%;
  min-height: 0;
  overflow: hidden;
}

.role-page__stage {
  position: relative;
  flex: 1;
  min-width: 0;
  min-height: 0;
}

.role-page__header {
  flex: 0 0 auto;
  padding: var(--space-2) var(--space-0);
}

.role-page__header-title {
  color: var(--color-text-primary);
  font-size: var(--font-size-lg);
  font-weight: 600;
}

.role-page__tabs {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
  overflow: hidden;
}

.role-page__tabs :deep(.el-tabs__header) {
  flex: 0 0 auto;
  margin-bottom: var(--space-3);
}

.role-page__tabs :deep(.el-tabs__content) {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  overscroll-behavior: contain;
  scrollbar-color: var(--color-border-base) transparent;
  scrollbar-width: thin;
}
</style>
