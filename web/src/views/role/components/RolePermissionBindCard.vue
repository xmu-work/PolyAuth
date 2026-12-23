<!-- 文件说明：RolePermissionBind卡片组件，负责对应业务区域的展示和交互。 -->

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { listRoles } from '@/api/role.api'
import {
  bindRolePermissions,
  getRolePermissions,
  listPermissions,
  listSystems,
  unbindRolePermissions,
} from '@/api/system.api'
import { OperationAction } from '@/constants/enums'
import {
  ADMIN_ACTION_PERMISSIONS as FP,
  isSystemLoginPermission,
} from '@/constants/permissions'
import { refreshAccessRoutes } from '@/router/access'
import { usePermissionStore } from '@/stores/permission.store'
import { buildPermissionTree, type PermissionTreeNode } from '@/utils/permissionTree'
import type { Role } from '@/types/role.types'
import type { Permission, System } from '@/types/system.types'

/** 所有角色内置、不在此展示/取消的权限编码 */
const BUILTIN_HIDDEN_CODES = new Set(['DATA_VIEW'])

const props = defineProps<{ roleId: number | null }>()

interface EffectiveBinding {
  permissionId: number
  sourceRoles: string[]
  direct: boolean
  inherited: boolean
}

const permissionStore = usePermissionStore()
const canBind = computed(() => permissionStore.canAccess(FP.ROLE_PERMISSION_BIND))
const canUnbind = computed(() => permissionStore.canAccess(FP.ROLE_PERMISSION_UNBIND))
const canEdit = computed(() => canBind.value || canUnbind.value)

const systems = ref<System[]>([])
const permissions = ref<Permission[]>([])
const selectedSystemId = ref<number | null>(null)
const bindings = ref<EffectiveBinding[]>([])
const draftDirectIds = ref<Set<number>>(new Set())
const treeKey = ref(0)
const loading = ref(false)
const saving = ref(false)
const error = ref<string | null>(null)

const bindingMap = computed(
  () => new Map(bindings.value.map((binding) => [binding.permissionId, binding])),
)

/** 当前系统下可配置的全部前端权限（排除内置数据查看） */
const currentSystemPermissions = computed(() =>
  permissions.value
    .filter(
      (permission) =>
        permission.systemId === selectedSystemId.value
        && !BUILTIN_HIDDEN_CODES.has(permission.permissionCode),
    )
    .sort((left, right) => left.sortNo - right.sortNo || left.id - right.id),
)

const currentPermissionMap = computed(
  () => new Map(currentSystemPermissions.value.map((permission) => [permission.id, permission])),
)

/** 权限树：登录权限排在最前，菜单与按钮按父子层级展示 */
const permissionTree = computed<PermissionTreeNode[]>(() => {
  const roots = buildPermissionTree(currentSystemPermissions.value)
  return [...roots].sort((left, right) => {
    const leftLogin = isSystemLoginPermission(left) ? 0 : 1
    const rightLogin = isSystemLoginPermission(right) ? 0 : 1
    return leftLogin - rightLogin || left.sortNo - right.sortNo || left.id - right.id
  })
})

const currentSystemLoginIds = computed(() =>
  currentSystemPermissions.value
    .filter((permission) => isSystemLoginPermission(permission))
    .map((permission) => permission.id),
)

const currentSystemIdSet = computed(
  () => new Set(currentSystemPermissions.value.map((permission) => permission.id)),
)

const originalDirectInSystem = computed(() => {
  const set = new Set<number>()
  for (const binding of bindings.value) {
    if (binding.direct && currentSystemIdSet.value.has(binding.permissionId)) {
      set.add(binding.permissionId)
    }
  }
  return set
})

const pendingToAdd = computed(() =>
  [...draftDirectIds.value].filter(
    (id) => currentSystemIdSet.value.has(id) && !originalDirectInSystem.value.has(id),
  ),
)

const pendingToRemove = computed(() =>
  [...originalDirectInSystem.value].filter((id) => !draftDirectIds.value.has(id)),
)

const hasUnsavedChanges = computed(
  () => pendingToAdd.value.length > 0 || pendingToRemove.value.length > 0,
)

const checkedCount = computed(() =>
  currentSystemPermissions.value.filter((permission) => isChecked(permission.id)).length,
)

onMounted(async () => {
  try {
    const systemList = await listSystems()
    systems.value = systemList
    const lists = await Promise.all(systemList.map((system) => listPermissions(system.id)))
    permissions.value = lists.flat()
    selectedSystemId.value = systemList[0]?.id ?? null
  } catch (caught) {
    error.value = caught instanceof Error ? caught.message : '权限目录加载失败'
  }
  await loadBindings()
})

watch(
  () => props.roleId,
  () => void loadBindings(),
  { immediate: true },
)

/** 切换系统时重置未保存草稿并强制重建树，避免节点渲染残留 */
watch(selectedSystemId, () => {
  resetDraftFromBindings()
  treeKey.value += 1
})

/** 重置当前状态并恢复初始值。 */
function resetDraftFromBindings(): void {
  draftDirectIds.value = new Set(
    bindings.value.filter((binding) => binding.direct).map((binding) => binding.permissionId),
  )
}

/** 加载绑定关系。 */
async function loadBindings(): Promise<void> {
  if (props.roleId === null) {
    bindings.value = []
    draftDirectIds.value = new Set()
    return
  }
  loading.value = true
  error.value = null
  try {
    const roles = await listRoles()
    const roleMap = new Map(roles.map((role) => [role.id, role]))
    const effectiveRoles = collectEffectiveRoles(props.roleId, roleMap)
    const permissionLists = await Promise.all(
      effectiveRoles.map((entry) => getRolePermissions(entry.role.id)),
    )
    const merged = new Map<number, EffectiveBinding>()
    effectiveRoles.forEach((entry, index) => {
      for (const binding of permissionLists[index] ?? []) {
        const existing = merged.get(binding.permissionId)
        if (existing) {
          if (!existing.sourceRoles.includes(entry.role.roleName)) {
            existing.sourceRoles.push(entry.role.roleName)
          }
          existing.direct ||= entry.direct
          existing.inherited ||= !entry.direct
        } else {
          merged.set(binding.permissionId, {
            permissionId: binding.permissionId,
            sourceRoles: [entry.role.roleName],
            direct: entry.direct,
            inherited: !entry.direct,
          })
        }
      }
    })
    bindings.value = [...merged.values()]
    resetDraftFromBindings()
    treeKey.value += 1
  } catch (caught) {
    bindings.value = []
    draftDirectIds.value = new Set()
    error.value = caught instanceof Error ? caught.message : '角色权限加载失败'
  } finally {
    loading.value = false
  }
}

/** 自身 + 全部父角色（多继承） */
function collectEffectiveRoles(
  roleId: number,
  roleMap: Map<number, Role>,
): Array<{ role: Role; direct: boolean }> {
  const result: Array<{ role: Role; direct: boolean }> = []
  const visited = new Set<number>()
  const queue: Array<{ id: number; direct: boolean }> = [{ id: roleId, direct: true }]
  while (queue.length > 0) {
    const current = queue.shift()
    if (!current || visited.has(current.id)) {
      continue
    }
    visited.add(current.id)
    const role = roleMap.get(current.id)
    if (!role) {
      continue
    }
    result.push({ role, direct: current.direct })
    const parentIds = role.parentIds ?? (role.parentId === undefined ? [] : [role.parentId])
    parentIds.forEach((parentId) => queue.push({ id: parentId, direct: false }))
  }
  return result
}

/** 判断当前对象是否满足 isInheritedOnly 所描述的条件。 */
function isInheritedOnly(permissionId: number): boolean {
  const binding = bindingMap.value.get(permissionId)
  return Boolean(binding?.inherited && !binding.direct)
}

/** 判断当前对象是否满足 isChecked 所描述的条件。 */
function isChecked(permissionId: number): boolean {
  return draftDirectIds.value.has(permissionId) || isInheritedOnly(permissionId)
}

/** 判断当前对象是否满足 isCheckboxDisabled 所描述的条件。 */
function isCheckboxDisabled(permissionId: number): boolean {
  if (!canEdit.value || isInheritedOnly(permissionId)) {
    return true
  }
  const checked = isChecked(permissionId)
  if (!checked && !canBind.value) {
    return true
  }
  if (checked && !canUnbind.value) {
    return true
  }
  return false
}

/** 封装 collectAncestorIds 对应的辅助计算、转换或状态操作。 */
function collectAncestorIds(permissionId: number): number[] {
  const ancestors: number[] = []
  let current = currentPermissionMap.value.get(permissionId)
  while (current?.parentId !== undefined && current.parentId !== null) {
    const parent = currentPermissionMap.value.get(current.parentId)
    if (!parent || ancestors.includes(parent.id)) {
      break
    }
    ancestors.push(parent.id)
    current = parent
  }
  return ancestors
}

/** 封装 collectDescendantIds 对应的辅助计算、转换或状态操作。 */
function collectDescendantIds(permissionId: number): number[] {
  const childrenByParent = new Map<number, number[]>()
  for (const permission of currentSystemPermissions.value) {
    if (permission.parentId !== undefined && permission.parentId !== null) {
      const list = childrenByParent.get(permission.parentId) ?? []
      list.push(permission.id)
      childrenByParent.set(permission.parentId, list)
    }
  }
  const descendants: number[] = []
  const queue = [...(childrenByParent.get(permissionId) ?? [])]
  while (queue.length > 0) {
    const id = queue.shift()
    if (id === undefined || descendants.includes(id)) {
      continue
    }
    descendants.push(id)
    const children = childrenByParent.get(id)
    if (children) {
      queue.push(...children)
    }
  }
  return descendants
}

/**
 * 勾选联动规则：
 * 1. 勾选任一节点时，自动联动勾选其祖先菜单与本系统的登录权限；
 * 2. 取消登录权限时，自动取消本系统全部可编辑节点；
 * 3. 取消菜单节点时，自动取消其所有可编辑后代节点。
 */
function handleToggle(permission: Permission, value: string | number | boolean): void {
  const checked = Boolean(value)
  const next = new Set(draftDirectIds.value)
  if (checked) {
    const toSelect = [
      permission.id,
      ...collectAncestorIds(permission.id),
      ...currentSystemLoginIds.value,
    ]
    for (const id of toSelect) {
      if (!isInheritedOnly(id)) {
        next.add(id)
      }
    }
  } else if (isSystemLoginPermission(permission)) {
    for (const item of currentSystemPermissions.value) {
      if (!isInheritedOnly(item.id)) {
        next.delete(item.id)
      }
    }
  } else {
    const toUnselect = [permission.id, ...collectDescendantIds(permission.id)]
    for (const id of toUnselect) {
      if (!isInheritedOnly(id)) {
        next.delete(id)
      }
    }
  }
  draftDirectIds.value = next
}

/** 保存变更。 */
async function saveChanges(): Promise<void> {
  if (props.roleId === null || !hasUnsavedChanges.value) {
    return
  }
  const addIds = pendingToAdd.value
  const removeIds = pendingToRemove.value
  saving.value = true
  try {
    if (addIds.length > 0) {
      await bindRolePermissions({
        roleId: props.roleId,
        permissionIds: addIds,
        allowedAction: OperationAction.ALL,
      })
    }
    if (removeIds.length > 0) {
      await unbindRolePermissions(props.roleId, removeIds)
    }
    ElMessage.success('角色权限已更新')
    await loadBindings()
    void refreshAccessRoutes(true)
  } finally {
    saving.value = false
  }
}

/** 封装 sourceRolesOf 对应的辅助计算、转换或状态操作。 */
function sourceRolesOf(permissionId: number): string[] {
  return bindingMap.value.get(permissionId)?.sourceRoles ?? []
}

/** 判断当前对象是否满足 isInherited 所描述的条件。 */
function isInherited(permissionId: number): boolean {
  return Boolean(bindingMap.value.get(permissionId)?.inherited)
}

/** 封装 permissionTypeLabel 对应的辅助计算、转换或状态操作。 */
function permissionTypeLabel(permission: Permission): string {
  if (isSystemLoginPermission(permission)) {
    return '登录权限'
  }
  return permission.permissionType === 'MENU' ? '菜单' : '按钮'
}
</script>

<template>
  <el-card v-loading="loading" class="role-permission-card" shadow="never">
    <template #header>
      <div class="role-permission-card__header">
        <div>
          <h2 class="role-permission-card__title">角色权限</h2>
          <p class="role-permission-card__hint">
            按系统以菜单/按钮树配置该角色权限；勾选子按钮会自动勾选父菜单与系统登录权限，继承自父角色的权限不可在此取消
          </p>
        </div>
        <div v-if="canEdit && roleId !== null" class="role-permission-card__actions">
          <el-button :disabled="!hasUnsavedChanges || saving" @click="resetDraftFromBindings">
            重置
          </el-button>
          <el-button
            data-testid="save-role-permissions"
            type="primary"
            :disabled="!hasUnsavedChanges"
            :loading="saving"
            @click="saveChanges"
          >
            保存权限变更
          </el-button>
        </div>
      </div>
    </template>

    <el-empty v-if="roleId === null" description="请先在角色列表中选择角色" :image-size="72" />
    <template v-else>
      <el-alert
        v-if="error"
        class="role-permission-card__error"
        type="error"
        :title="error"
        :closable="false"
        show-icon
      />
      <div class="role-permission-card__toolbar">
        <el-select
          v-model="selectedSystemId"
          placeholder="请选择系统"
          class="role-permission-card__system-select"
        >
          <el-option
            v-for="system in systems"
            :key="system.id"
            :label="system.systemName"
            :value="system.id"
          />
        </el-select>
        <span class="role-permission-card__summary">
          已选 {{ checkedCount }} / {{ currentSystemPermissions.length }} 项
        </span>
      </div>

      <el-empty
        v-if="permissionTree.length === 0"
        description="当前系统暂无可配置的菜单或按钮权限"
        :image-size="72"
      />
      <div v-else class="role-permission-card__tree-box">
        <el-tree
          :key="treeKey"
          :data="permissionTree"
          node-key="id"
          default-expand-all
          :expand-on-click-node="false"
          :props="{ label: 'permissionName', children: 'children' }"
        >
          <template #default="{ data }">
            <div class="role-permission-card__node">
              <el-checkbox
                v-if="canEdit"
                :data-testid="`perm-checkbox-${data.id}`"
                :model-value="isChecked(data.id)"
                :disabled="isCheckboxDisabled(data.id)"
                @change="handleToggle(data, $event)"
              />
              <span
                class="role-permission-card__node-name"
                :class="{ 'role-permission-card__node-name--active': isChecked(data.id) }"
              >
                {{ data.permissionName }}
              </span>
              <el-tag
                size="small"
                :type="isSystemLoginPermission(data) ? 'success' : data.permissionType === 'MENU' ? 'primary' : 'info'"
                effect="plain"
              >
                {{ permissionTypeLabel(data) }}
              </el-tag>
              <el-tag
                v-for="roleName in sourceRolesOf(data.id)"
                :key="roleName"
                size="small"
                type="info"
                effect="plain"
                class="role-permission-card__source"
              >
                {{ roleName }}
              </el-tag>
              <el-tag v-if="isInherited(data.id)" size="small" type="warning" effect="light">
                继承
              </el-tag>
            </div>
          </template>
        </el-tree>
      </div>
    </template>
  </el-card>
</template>

<style scoped>
.role-permission-card {
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
}

.role-permission-card__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
}

.role-permission-card__actions {
  display: flex;
  flex-shrink: 0;
  gap: var(--space-2);
}

.role-permission-card__title {
  margin: var(--space-0);
  color: var(--color-text-primary);
  font-size: var(--font-size-lg);
}

.role-permission-card__hint {
  margin: var(--space-1) var(--space-0) var(--space-0);
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
}

.role-permission-card__error {
  margin-bottom: var(--space-3);
}

.role-permission-card__toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  margin-bottom: var(--space-3);
}

.role-permission-card__system-select {
  width: 280px;
}

.role-permission-card__summary {
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
}

.role-permission-card__tree-box {
  max-height: var(--layout-content-min-height);
  overflow-y: auto;
  padding: var(--space-2);
  border: var(--border-width-base) solid var(--color-border-light);
  border-radius: var(--radius-md);
}

.role-permission-card__node {
  display: flex;
  flex: 1;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
  min-width: 0;
  padding: var(--space-1) var(--space-0);
}

.role-permission-card__node-name {
  color: var(--color-text-secondary);
  font-size: var(--font-size-base);
}

.role-permission-card__node-name--active {
  color: var(--color-text-primary);
  font-weight: 500;
}

.role-permission-card__source {
  margin-right: var(--space-1);
}

@media (width <= 720px) {
  .role-permission-card__header,
  .role-permission-card__toolbar {
    flex-direction: column;
    align-items: stretch;
  }

  .role-permission-card__system-select {
    width: 100%;
  }
}
</style>
