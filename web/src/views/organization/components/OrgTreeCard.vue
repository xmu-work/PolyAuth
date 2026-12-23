<!-- 文件说明：组织树卡片组件，负责对应业务区域的展示和交互。 -->

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import { moveOrg } from '@/api/org.api'
import type { BusinessError } from '@/utils/request'
import { useDict } from '@/composables/useDict'
import {
  loadFullOrgTree,
  type OrgTreeNode,
  type OrgTreeNodeWithChildren,
  type TreeNodeLike,
} from '@/composables/useOrgTree'
import { OrgType, type OrgTypeCode } from '@/constants/enums'
import { ADMIN_ACTION_PERMISSIONS as FP } from '@/constants/permissions'
import { usePermissionStore } from '@/stores/permission.store'
import OrgMoveDialog from './OrgMoveDialog.vue'

const props = defineProps<{
  reloadSignal: number
  selectedOrgId: number | null
}>()

const emit = defineEmits<{ select: [orgId: number | null] }>()

const { dictLabel, orgTypeOptions } = useDict()
const permissionStore = usePermissionStore()
const canMoveOrg = computed(() => permissionStore.canAccess(FP.ORG_MOVE))

/** 组织类型 → 徽标配色（视觉映射，文案仍出自 dict store，契约 9.2-7） */
type TagType = 'primary' | 'success' | 'info' | 'warning' | 'danger'
const ORG_TYPE_TAG: Record<OrgTypeCode, TagType> = {
  [OrgType.HQ]: 'primary',
  [OrgType.BRANCH]: 'warning',
  [OrgType.DEPT]: 'success',
  [OrgType.PROJECT]: 'info',
}

const treeRef = ref<{ setCurrentKey: (key: number | null) => void }>()
const treeKey = ref(0)
const liveExpandedIds = new Set<number>()
const initialExpandedKeys = ref<number[]>([])
const treeData = ref<OrgTreeNodeWithChildren[]>([])
const rootCount = ref(-1)
const initializing = ref(true)
const rootError = ref<string | null>(null)

const conflictTargetId = ref<number | null>(null)
let conflictTimer: number | null = null

const moveDialogVisible = ref(false)
const moveSubmitting = ref(false)
const moveSource = ref<OrgTreeNode | null>(null)
const moveTarget = ref<OrgTreeNode | null>(null)

/** 一次性加载完整组织树，叶子节点无子节点时 el-tree 不显示展开箭头 */
async function loadTreeData(): Promise<void> {
  rootError.value = null
  try {
    const tree = await loadFullOrgTree()
    treeData.value = tree
    rootCount.value = tree.length
  } catch (caught) {
    treeData.value = []
    rootCount.value = -1
    rootError.value = caught instanceof Error ? caught.message : '组织树加载失败'
  }
}

/** 处理当前交互或业务事件并同步相关状态。 */
function handleNodeClick(data: OrgTreeNode): void {
  emit('select', data.id)
}

/** node-expand / node-collapse 事件签名是 (data, node, instance)，节点对象在第二个参数 */
function handleNodeExpand(data: unknown, node: TreeNodeLike): void {
  if (node.isLeaf || (node.loaded && (node.childNodes?.length ?? 0) === 0)) {
    return
  }
  const id = node.data?.id ?? (data as Partial<OrgTreeNode> | null)?.id
  if (id !== undefined) {
    liveExpandedIds.add(id)
  }
}

/** 移除目标对象或解除对应关系。 */
function removeSubtreeExpandedIds(node: TreeNodeLike): void {
  const id = node.data?.id
  if (id !== undefined) {
    liveExpandedIds.delete(id)
  }
  node.childNodes?.forEach((child) => removeSubtreeExpandedIds(child))
}

/** 处理当前交互或业务事件并同步相关状态。 */
function handleNodeCollapse(data: unknown, node: TreeNodeLike): void {
  const id = node.data?.id ?? (data as Partial<OrgTreeNode> | null)?.id
  if (id !== undefined) {
    liveExpandedIds.delete(id)
  }
  removeSubtreeExpandedIds(node)
}

/** 重建树（保留展开与选中），用于新增/移动后的刷新 */
async function reloadTree(): Promise<void> {
  initializing.value = true
  initialExpandedKeys.value = Array.from(liveExpandedIds)
  await loadTreeData()
  treeKey.value += 1
  initializing.value = false
  await nextTick()
  if (props.selectedOrgId !== null) {
    treeRef.value?.setCurrentKey(props.selectedOrgId)
  }
}

onMounted(() => {
  void loadTreeData().finally(() => {
    initializing.value = false
  })
})

watch(
  () => props.reloadSignal,
  () => void reloadTree(),
)

/* ---------------- 拖拽移动（契约 8.3：拖拽 + L2 确认；3003 还原并标红目标） ---------------- */

/** 顶级根节点无移动语义，不允许拖拽 */
function handleAllowDrag(node: TreeNodeLike): boolean {
  return node.level > 1
}

/** 判断当前对象是否满足 isDescendantNode 所描述的条件。 */
function isDescendantNode(
  node: TreeNodeLike | null | undefined,
  ancestorId: number | undefined,
): boolean {
  let current = node
  while (current && current.level > 0) {
    if (current.data.id !== undefined && current.data.id === ancestorId) {
      return true
    }
    current = current.parent ?? null
  }
  return false
}

/** 处理当前交互或业务事件并同步相关状态。 */
function handleAllowDrop(
  dragging: TreeNodeLike,
  target: TreeNodeLike,
  dropType: string,
): boolean {
  const draggingId = dragging.data.id
  if (dropType === 'inner') {
    return !isDescendantNode(target, draggingId)
  }
  // before/after：等同挂到 target.parent 下；根层级与自身子级均不允许
  if (target.level <= 1) {
    return false
  }
  const parent = target.parent ?? null
  return (
    parent !== null &&
    parent.level > 0 &&
    parent.data.id !== draggingId &&
    !isDescendantNode(parent, draggingId)
  )
}

/** 处理当前交互或业务事件并同步相关状态。 */
function handleNodeDrop(dragging: TreeNodeLike, target: TreeNodeLike, dropType: string): void {
  const newParent = dropType === 'inner' ? target : (target.parent ?? null)
  if (!newParent || newParent.level === 0) {
    void reloadTree()
    return
  }
  if (newParent.data.id === dragging.data.parentId) {
    ElMessage.info('已在同一父节点下，位置未变化')
    void reloadTree()
    return
  }
  moveSource.value = dragging.data as OrgTreeNode
  moveTarget.value = newParent.data as OrgTreeNode
  moveDialogVisible.value = true
}

/** 处理当前交互或业务事件并同步相关状态。 */
async function handleMoveConfirm(): Promise<void> {
  if (!moveSource.value || !moveTarget.value) {
    return
  }
  const source = moveSource.value
  const target = moveTarget.value
  moveSubmitting.value = true
  try {
    await moveOrg(source.id, { newParentId: target.id })
    ElMessage.success(`「${source.orgName}」已移动到「${target.orgName}」下`)
    moveDialogVisible.value = false
    await reloadTree()
  } catch (error) {
    // 错误提示由响应拦截器统一 toast（契约 4.6）；此处仅做 3003 的结构还原与冲突标红
    moveDialogVisible.value = false
    const business = error as BusinessError
    if (business && typeof business === 'object' && business.code === 3003) {
      markConflictTarget(target.id)
    }
    await reloadTree()
  } finally {
    moveSubmitting.value = false
  }
}

/** 3003：标红目标节点（契约 8.3），数秒后自动消除 */
function markConflictTarget(orgId: number): void {
  conflictTargetId.value = orgId
  if (conflictTimer !== null) {
    window.clearTimeout(conflictTimer)
  }
  conflictTimer = window.setTimeout(() => {
    conflictTargetId.value = null
  }, 5000)
}

onBeforeUnmount(() => {
  if (conflictTimer !== null) {
    window.clearTimeout(conflictTimer)
  }
})
</script>

<template>
  <!-- 视觉组件（契约 9.1-3）：只承载「组织结构树」这一块视觉区域 -->
  <el-card class="org-tree-card" shadow="never">
    <template #header>
      <div class="org-tree-card__header">
        <div>
          <h2 class="org-tree-card__title">组织结构树</h2>
          <p class="org-tree-card__hint">点击节点查看详情；拖拽节点到目标父节点发起移动</p>
        </div>
        <el-button :icon="Refresh" text bg @click="reloadTree">刷新</el-button>
      </div>
    </template>

    <el-result v-if="rootError" icon="error" title="组织树加载失败" :sub-title="rootError">
      <template #extra>
        <el-button type="primary" @click="reloadTree">重试</el-button>
      </template>
    </el-result>
    <!-- 树常驻挂载：加载与错误态用遮罩/结果页承接，避免节点展开状态丢失 -->
    <el-empty
      v-else-if="!initializing && rootCount === 0"
      description="暂无组织数据"
    />
    <div v-else v-loading="initializing" class="org-tree-card__body">
      <el-tree
        :key="treeKey"
        ref="treeRef"
        node-key="id"
        highlight-current
        :draggable="canMoveOrg"
        :data="treeData"
        :props="{ label: 'orgName', children: 'children' }"
        :default-expanded-keys="initialExpandedKeys"
        :current-node-key="selectedOrgId ?? undefined"
        :allow-drag="handleAllowDrag"
        :allow-drop="handleAllowDrop"
        @node-click="handleNodeClick"
        @node-expand="handleNodeExpand"
        @node-collapse="handleNodeCollapse"
        @node-drop="handleNodeDrop"
      >
        <template #default="{ data }">
          <div
            class="org-tree-node"
            :class="{ 'org-tree-node--conflict': conflictTargetId === data.id }"
          >
            <span class="org-tree-node__name">{{ data.orgName }}</span>
            <span class="org-tree-node__code">{{ data.orgCode }}</span>
            <el-tag
              size="small"
              :type="ORG_TYPE_TAG[data.orgType as OrgTypeCode] ?? 'info'"
              effect="light"
            >
              {{ dictLabel(orgTypeOptions, data.orgType) }}
            </el-tag>
          </div>
        </template>
      </el-tree>
    </div>
  </el-card>

  <OrgMoveDialog
    v-model="moveDialogVisible"
    :source="moveSource"
    :target-parent="moveTarget"
    :loading="moveSubmitting"
    @confirm="handleMoveConfirm"
  />
</template>

<style scoped>
.org-tree-card {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
  overflow: hidden;
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
}

.org-tree-card :deep(.el-card__header) {
  flex: 0 0 auto;
}

.org-tree-card :deep(.el-card__body) {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-height: 0;
  overflow: hidden;
}

.org-tree-card__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
}

.org-tree-card__title {
  margin: var(--space-0);
  color: var(--color-text-primary);
  font-size: var(--font-size-lg);
}

.org-tree-card__hint {
  margin: var(--space-2) var(--space-0) var(--space-0);
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
}

.org-tree-card__body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  overscroll-behavior: contain;
  scrollbar-color: var(--color-border-base) transparent;
  scrollbar-width: thin;
}

.org-tree-node {
  display: flex;
  flex: 1;
  align-items: center;
  gap: var(--space-2);
  min-width: 0;
  padding-right: var(--space-2);
}

.org-tree-node__name {
  overflow: hidden;
  color: var(--color-text-primary);
  font-size: var(--font-size-base);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.org-tree-node__code {
  overflow: hidden;
  color: var(--color-text-placeholder);
  font-size: var(--font-size-xs);
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 3003 移动非法时的目标节点标红（契约 8.3） */
.org-tree-node--conflict {
  padding: var(--space-1) var(--space-2);
  border-radius: var(--radius-md);
  animation: org-tree-conflict-blink 1s ease-in-out infinite;
}

.org-tree-node--conflict .org-tree-node__name,
.org-tree-node--conflict .org-tree-node__code {
  color: var(--color-danger);
  font-weight: 600;
}

@keyframes org-tree-conflict-blink {
  0%,
  100% {
    background: var(--color-bg-card);
  }

  50% {
    background: var(--color-primary-light-9);
  }
}
</style>
