<!-- 文件说明：用户页面组件，负责组织该模块的数据加载、状态管理和用户交互。 -->

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { changeUserStatus } from '@/api/user.api'
import OrgFilterTree from './components/OrgFilterTree.vue'
import UserTableCard from './components/UserTableCard.vue'
import UserCreateDialog from './components/UserCreateDialog.vue'
import UserSealDialog from './components/UserSealDialog.vue'
import UserDetailDrawer from './components/UserDetailDrawer.vue'
import UserRoleGrantDialog from './components/UserRoleGrantDialog.vue'
import UserTransferDialog from './components/UserTransferDialog.vue'
import ResizableSplit from '@/components/workspace/ResizableSplit.vue'
import WorkspaceRegion from '@/components/workspace/WorkspaceRegion.vue'
import type { User } from '@/types/user.types'

/** 左组织筛选树 + 右用户列表的主页（契约 8.4）：本组件只负责布局与子组件协同 */
const selectedOrgId = ref<number | null>(null)
const treeReloadSignal = ref(0)
const tableReloadSignal = ref(0)
const detailReloadSignal = ref(0)
const createDialogVisible = ref(false)

const sealDialogVisible = ref(false)
const sealSubmitting = ref(false)
const sealingUser = ref<User | null>(null)

const detailDrawerVisible = ref(false)
const detailUserId = ref<number | null>(null)
const transferDialogVisible = ref(false)
const transferringUser = ref<User | null>(null)
const roleGrantDialogVisible = ref(false)
const roleGrantUser = ref<User | null>(null)

/** 处理选择。 */
function handleSelect(orgId: number | null): void {
  selectedOrgId.value = orgId
}

/** 处理创建。 */
function handleCreated(): void {
  tableReloadSignal.value += 1
}

/** 处理封存。 */
function handleSeal(user: User): void {
  sealingUser.value = user
  sealDialogVisible.value = true
}

/** 处理封存确认。 */
async function handleSealConfirm(reason: string): Promise<void> {
  if (!sealingUser.value) {
    return
  }
  const userId = sealingUser.value.id
  sealSubmitting.value = true
  try {
    const updated = await changeUserStatus(userId, { targetStatus: 'SEALED', reason })
    ElMessage.success(`用户「${updated.realName}」已封存，其角色已解绑、令牌已吊销`)
    sealDialogVisible.value = false
    tableReloadSignal.value += 1
  } catch {
    // 3004 等提示由拦截器统一 toast；保持对话框开启便于重试或取消
  } finally {
    sealSubmitting.value = false
  }
}

/** 处理详情。 */
function handleDetail(user: User): void {
  detailUserId.value = user.id
  detailDrawerVisible.value = true
}

/** 处理转移。 */
function handleTransfer(user: User): void {
  transferringUser.value = user
  transferDialogVisible.value = true
}

/** 处理转移。 */
function handleTransferred(): void {
  tableReloadSignal.value += 1
}

/** 处理当前交互或业务事件并同步相关状态。 */
function handleManageRoles(user: User): void {
  roleGrantUser.value = user
  roleGrantDialogVisible.value = true
}

/** 处理角色变更。 */
function handleRolesChanged(): void {
  tableReloadSignal.value += 1
  detailReloadSignal.value += 1
}
</script>

<template>
  <!-- 纯布局容器（契约 9.1-1）：只负责 grid 划分与间距 -->
  <div class="user-page">
    <div class="user-page__stage workspace-stage">
      <ResizableSplit
        direction="horizontal"
        divider-label="调整组织筛选宽度"
        :initial-size="340"
        :min-size="260"
        :min-other-size="480"
        :stack-at="1080"
        storage-key="user"
      >
        <template #first>
          <WorkspaceRegion panel-id="user-org" label="组织筛选">
            <OrgFilterTree
              :selected-org-id="selectedOrgId"
              :reload-signal="treeReloadSignal"
              @select="handleSelect"
            />
          </WorkspaceRegion>
        </template>
        <template #second>
          <WorkspaceRegion panel-id="user-table" label="用户列表">
            <UserTableCard
              :org-id="selectedOrgId"
              :reload-signal="tableReloadSignal"
              @create="createDialogVisible = true"
              @seal="handleSeal"
              @detail="handleDetail"
              @transfer="handleTransfer"
              @manage-roles="handleManageRoles"
            />
          </WorkspaceRegion>
        </template>
      </ResizableSplit>
    </div>
    <UserCreateDialog v-model="createDialogVisible" @success="handleCreated" />
    <UserSealDialog
      v-model="sealDialogVisible"
      :user="sealingUser"
      :loading="sealSubmitting"
      @confirm="handleSealConfirm"
    />
    <UserDetailDrawer
      v-model="detailDrawerVisible"
      :user-id="detailUserId"
      :reload-signal="detailReloadSignal"
      @manage-roles="handleManageRoles"
    />
    <UserRoleGrantDialog
      v-model="roleGrantDialogVisible"
      :user="roleGrantUser"
      @changed="handleRolesChanged"
    />
    <UserTransferDialog
      v-model="transferDialogVisible"
      :user="transferringUser"
      @success="handleTransferred"
    />
  </div>
</template>

<style scoped>
.user-page {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
  min-height: 0;
  overflow: hidden;
}

.user-page__stage {
  position: relative;
  flex: 1;
  min-width: 0;
  min-height: 0;
}
</style>
