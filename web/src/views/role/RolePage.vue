<!-- 文件说明：角色页面组件，负责组织该模块的数据加载、状态管理和用户交互。 -->

<script setup lang="ts">
import { ref } from 'vue'
import RoleListCard from './components/RoleListCard.vue'
import RoleDetailCard from './components/RoleDetailCard.vue'
import RoleCreateDialog from './components/RoleCreateDialog.vue'
import RoleConstraintCard from './components/RoleConstraintCard.vue'
import RoleGovernanceCard from './components/RoleGovernanceCard.vue'
import RoleMembersCard from './components/RoleMembersCard.vue'
import RolePermissionBindCard from './components/RolePermissionBindCard.vue'
import WorkspaceRegion from '@/components/workspace/WorkspaceRegion.vue'

/** 角色管理：列表页 → 详情页；详情页通过顶部标签栏切换角色详情、权限、成员与治理配置。 */
type RolePanel = 'detail' | 'permissions' | 'members' | 'governance' | 'constraints'

const mode = ref<'list' | 'detail'>('list')
const selectedRoleId = ref<number | null>(null)
const activePanel = ref<RolePanel>('detail')
const listReloadSignal = ref(0)
const detailReloadSignal = ref(0)
const createDialogVisible = ref(false)

/** 处理详情。 */
function handleDetail(roleId: number): void {
  selectedRoleId.value = roleId
  activePanel.value = 'detail'
  mode.value = 'detail'
}

/** 处理当前交互或业务事件并同步相关状态。 */
function handleBack(): void {
  mode.value = 'list'
  selectedRoleId.value = null
  activePanel.value = 'detail'
  listReloadSignal.value += 1
}

/** 处理角色创建。 */
function handleRoleCreated(): void {
  listReloadSignal.value += 1
  detailReloadSignal.value += 1
}
</script>

<template>
  <div class="role-page">
    <template v-if="mode === 'list'">
      <div class="role-page__stage workspace-stage">
        <WorkspaceRegion panel-id="role-list" label="角色列表">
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


      <div class="role-page__stage workspace-stage">
        <WorkspaceRegion panel-id="role-detail" label="角色详情">
          <el-tabs v-model="activePanel" class="role-page__tabs">
            <el-tab-pane label="角色详情" name="detail">
              <RoleDetailCard
                v-if="activePanel === 'detail'"
                :role-id="selectedRoleId"
                :reload-signal="detailReloadSignal"
              />
            </el-tab-pane>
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
