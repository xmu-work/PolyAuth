<!-- 文件说明：用户表格卡片组件，负责对应业务区域的展示和交互。 -->

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import dayjs from 'dayjs'
import { ElMessage } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import { listRoles, listUserRoles } from '@/api/role.api'
import { changeUserStatus } from '@/api/user.api'
import { useDict } from '@/composables/useDict'
import { useOrgNames } from '@/composables/useOrgTree'
import { useTable } from '@/composables/useTable'
import { searchUsersPage } from '@/composables/useUserOptions'
import { AccountStatus, GrantStatus, type AccountStatusCode } from '@/constants/enums'
import { ADMIN_ACTION_PERMISSIONS as FP } from '@/constants/permissions'
import { usePermissionStore } from '@/stores/permission.store'
import type { Role } from '@/types/role.types'
import type { User } from '@/types/user.types'
import { formatDateTime } from '@/utils/time'

/**
 * 用户列表卡片（契约 8.4 / 9.2-1 标准骨架）：
 * 查询区（支持账号/姓名跨页搜索与状态筛选）+ 工具栏 + 表格（含生效角色列与角色管理入口）+ 分页。
 */
const props = defineProps<{
  orgId: number | null
  reloadSignal: number
}>()

const emit = defineEmits<{
  create: []
  seal: [user: User]
  detail: [user: User]
  transfer: [user: User]
  manageRoles: [user: User]
}>()

const { dictLabel, accountStatusOptions } = useDict()
const { resolve: resolveOrgNames, nameOf } = useOrgNames()
const permissionStore = usePermissionStore()
const canTransferUser = computed(() => permissionStore.canAccess(FP.USER_TRANSFER))
/** 停用/启用/解锁与封存权限解耦判断，当前兼容后端 USER_STATUS */
const canDisableUser = computed(() => permissionStore.canAccess(FP.USER_STATUS))
const canSealUser = computed(() => permissionStore.canAccess(FP.USER_STATUS))
const canManageRoles = computed(
  () => permissionStore.canAccess(FP.ROLE_ASSIGN) || permissionStore.canAccess(FP.ROLE_REVOKE),
)

/** 状态 → Tag 配色（视觉映射，文案出自 dict store） */
type TagType = 'primary' | 'success' | 'info' | 'warning' | 'danger'
const STATUS_TAG: Record<AccountStatusCode, TagType> = {
  [AccountStatus.NORMAL]: 'success',
  [AccountStatus.DISABLED]: 'info',
  [AccountStatus.SEALED]: 'danger',
  [AccountStatus.LOCKED]: 'warning',
}

/* ---------------- 查询区：显式触发（契约 9.2-1） ---------------- */

const draftKeyword = ref('')
const appliedKeyword = ref('')
const draftStatus = ref<AccountStatusCode | ''>('')
const appliedStatus = ref<AccountStatusCode | ''>('')

const roleNameById = ref<Record<number, string>>({})
const userRolesMap = ref<Record<number, string[]>>({})
let roleRequestSerial = 0

/** 按当前分页和筛选条件请求表格数据。 */
const fetcher = (params: Record<string, unknown>) =>
  searchUsersPage({
    page: params.page as number,
    size: params.size as number,
    orgId: props.orgId ?? undefined,
    accountStatus: appliedStatus.value || undefined,
    keyword: appliedKeyword.value || undefined,
  })

const { rows, total, page, size, loading, error, load } = useTable<User>(fetcher)

/** 确保角色目录。 */
async function ensureRoleCatalog(): Promise<void> {
  if (Object.keys(roleNameById.value).length > 0) {
    return
  }
  try {
    const roles: Role[] = await listRoles()
    roleNameById.value = Object.fromEntries(roles.map((role) => [role.id, role.roleName]))
  } catch {
    // 角色目录不可读时静默降级，不阻断用户列表主视图
  }
}

/** 解析当前页面角色。 */
async function resolveCurrentPageRoles(users: User[]): Promise<void> {
  const serial = ++roleRequestSerial
  if (users.length === 0) {
    userRolesMap.value = {}
    return
  }
  await ensureRoleCatalog()
  const entries = await Promise.all(
    users.map(async (user) => {
      try {
        const grants = await listUserRoles(user.id)
        const now = dayjs()
        const activeNames: string[] = []
        for (const grant of grants) {
          const expired = grant.expireTime ? dayjs(grant.expireTime).isBefore(now) : false
          if (grant.status !== GrantStatus.ACTIVE || expired) {
            continue
          }
          const name = roleNameById.value[grant.roleId] ?? `角色 #${grant.roleId}`
          if (!activeNames.includes(name)) {
            activeNames.push(name)
          }
        }
        return [user.id, activeNames] as const
      } catch {
        return [user.id, [] as string[]] as const
      }
    }),
  )
  if (serial !== roleRequestSerial) {
    return
  }
  userRolesMap.value = Object.fromEntries(entries)
}

/** 重新加载目标数据并同步最新状态。 */
async function refresh(nextPage = page.value): Promise<void> {
  await load(nextPage)
  await Promise.all([
    resolveOrgNames(rows.value.map((row) => row.orgId)),
    resolveCurrentPageRoles(rows.value),
  ])
}

/** 应用查询。 */
function applyQuery(): void {
  appliedKeyword.value = draftKeyword.value.trim()
  appliedStatus.value = draftStatus.value
  void refresh(1)
}

/** 重置查询。 */
function resetQuery(): void {
  draftKeyword.value = ''
  appliedKeyword.value = ''
  draftStatus.value = ''
  appliedStatus.value = ''
  void refresh(1)
}

watch(
  () => props.orgId,
  () => void refresh(1),
)

onMounted(() => {
  void refresh(1)
})

watch(
  () => props.reloadSignal,
  () => void refresh(),
)

/* ---------------- 状态变更（契约 8.4：分级确认；成功后刷新） ---------------- */

const changingIds = ref<number[]>([])

/** 修改状态。 */
async function changeStatus(user: User, targetStatus: AccountStatusCode, reason?: string) {
  changingIds.value.push(user.id)
  try {
    const updated = await changeUserStatus(user.id, { targetStatus, reason })
    ElMessage.success(
      `用户「${updated.realName}」状态已变更为「${dictLabel(accountStatusOptions.value, targetStatus)}」`,
    )
  } catch {
    // 3004 等错误提示由拦截器统一 toast；此处仅刷新列表同步真实状态
  } finally {
    changingIds.value = changingIds.value.filter((id) => id !== user.id)
    void refresh()
  }
}

/* el-table 插槽 row 为宽类型（DefaultRow），经此处收窄为 User 供模板调用 */

/** 封装 asUser 对应的辅助计算、转换或状态操作。 */
function asUser(row: unknown): User {
  return row as User
}

/** 封装 statusOf 对应的辅助计算、转换或状态操作。 */
function statusOf(row: unknown): AccountStatusCode {
  return (row as User).accountStatus
}

/** 封装 rolesOf 对应的辅助计算、转换或状态操作。 */
function rolesOf(row: unknown): string[] {
  return userRolesMap.value[(row as User).id] ?? []
}

/** 封装与详情相关的辅助处理能力。 */
function detail(row: unknown): void {
  emit('detail', row as User)
}

/** 封存并返回处理结果。 */
function seal(row: unknown): void {
  emit('seal', row as User)
}

/** 把目标对象转移至新的归属位置。 */
function transfer(row: unknown): void {
  emit('transfer', row as User)
}

/** 封装 manageRoles 对应的辅助计算、转换或状态操作。 */
function manageRoles(row: unknown): void {
  emit('manageRoles', row as User)
}

/** 封装 disable 对应的辅助计算、转换或状态操作。 */
function disable(row: unknown): void {
  void changeStatus(row as User, AccountStatus.DISABLED)
}

/** 封装 enable 对应的辅助计算、转换或状态操作。 */
function enable(row: unknown): void {
  void changeStatus(row as User, AccountStatus.NORMAL)
}

/** 封装 rowChanging 对应的辅助计算、转换或状态操作。 */
function rowChanging(row: unknown): boolean {
  return changingIds.value.includes((row as User).id)
}
</script>

<template>
  <!-- 视觉组件（契约 9.1-3）：承载「用户列表」这一块视觉区域 -->
  <el-card class="user-table-card" shadow="never">
    <template #header>
      <div class="user-table-card__header">
        <div>
          <h2 class="user-table-card__title">用户列表</h2>
          <p class="user-table-card__hint">共 {{ total }} 人 · 支持按账号/姓名搜索与直接管理角色</p>
        </div>
        <el-button v-perm="FP.USER_CREATE" type="primary" :icon="Plus" @click="emit('create')">新建用户</el-button>
      </div>
    </template>

    <el-form class="user-table-card__query" inline @submit.prevent="applyQuery">
      <el-form-item label="账号/姓名">
        <el-input
          v-model="draftKeyword"
          data-testid="user-keyword-input"
          clearable
          :prefix-icon="Search"
          placeholder="输入账号或姓名"
          class="user-table-card__keyword-input"
        />
      </el-form-item>
      <el-form-item label="账号状态">
        <el-select
          v-model="draftStatus"
          placeholder="全部"
          clearable
          class="user-table-card__status-select"
        >
          <el-option
            v-for="option in accountStatusOptions"
            :key="option.value"
            :label="option.label"
            :value="option.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="applyQuery">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-alert
      v-if="error"
      class="user-table-card__error"
      type="error"
      :title="error"
      :closable="false"
      show-icon
    >
      <el-button size="small" type="primary" @click="refresh()">重试</el-button>
    </el-alert>

    <div v-else class="user-table-card__table-wrap">
    <el-table v-loading="loading" :data="rows" height="100%" class="user-table-card__table">
      <el-table-column prop="userNo" label="账号" min-width="95" />
      <el-table-column prop="realName" label="姓名" min-width="100" />
      <el-table-column label="角色" min-width="170">
        <template #default="{ row }">
          <div v-if="rolesOf(row).length > 0" class="user-table-card__roles">
            <el-tag
              v-for="roleName in rolesOf(row).slice(0, 2)"
              :key="roleName"
              size="small"
              type="primary"
              effect="light"
            >
              {{ roleName }}
            </el-tag>
            <el-tooltip
              v-if="rolesOf(row).length > 2"
              :content="rolesOf(row).join('、')"
              placement="top"
            >
              <el-tag size="small" type="info" effect="plain">
                +{{ rolesOf(row).length - 2 }}
              </el-tag>
            </el-tooltip>
          </div>
          <span v-else class="user-table-card__empty-role">无角色</span>
        </template>
      </el-table-column>
      <el-table-column label="所属组织" min-width="130">
        <template #default="{ row }">{{ nameOf(asUser(row).orgId) }}</template>
      </el-table-column>
      <el-table-column label="岗位" min-width="100">
        <template #default="{ row }">{{ asUser(row).post ?? '—' }}</template>
      </el-table-column>
      <el-table-column label="状态" min-width="90">
        <template #default="{ row }">
          <el-tag :type="STATUS_TAG[statusOf(row)]" effect="light">
            {{ dictLabel(accountStatusOptions, statusOf(row)) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="phoneMasked" label="手机号" min-width="125">
        <template #default="{ row }">{{ asUser(row).phoneMasked ?? '—' }}</template>
      </el-table-column>
      <el-table-column label="最近登录" min-width="155">
        <template #default="{ row }">{{ formatDateTime(asUser(row).lastLoginAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="250" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="detail(row)">详情</el-button>
          <el-button
            v-if="canManageRoles"
            link
            type="primary"
            @click="manageRoles(row)"
          >
            角色
          </el-button>
          <el-button
            v-if="canTransferUser && statusOf(row) !== AccountStatus.SEALED"
            link
            type="primary"
            @click="transfer(row)"
          >
            调岗
          </el-button>
          <el-popconfirm
            v-if="canDisableUser && statusOf(row) === AccountStatus.NORMAL"
            title="确认停用该用户？停用后将无法登录"
            confirm-button-text="确认"
            cancel-button-text="取消"
            @confirm="disable(row)"
          >
            <template #reference>
              <el-button link type="warning" :disabled="rowChanging(row)">停用</el-button>
            </template>
          </el-popconfirm>
          <el-popconfirm
            v-if="canDisableUser && statusOf(row) === AccountStatus.DISABLED"
            title="确认启用该用户？"
            confirm-button-text="确认"
            cancel-button-text="取消"
            @confirm="enable(row)"
          >
            <template #reference>
              <el-button link type="success" :disabled="rowChanging(row)">启用</el-button>
            </template>
          </el-popconfirm>
          <el-popconfirm
            v-if="canDisableUser && statusOf(row) === AccountStatus.LOCKED"
            title="确认解锁该用户？"
            confirm-button-text="确认"
            cancel-button-text="取消"
            @confirm="enable(row)"
          >
            <template #reference>
              <el-button link type="success" :disabled="rowChanging(row)">解锁</el-button>
            </template>
          </el-popconfirm>
          <!-- SEALED 走 L2 高危对话框（契约 9.2-2），由页面承接 -->
          <el-button
            v-if="canSealUser && statusOf(row) === AccountStatus.NORMAL"
            link
            type="danger"
            :disabled="rowChanging(row)"
            @click="seal(row)"
          >
            封存
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    </div>

    <div class="user-table-card__pagination">
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :total="total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        @current-change="refresh()"
        @size-change="refresh(1)"
      />
    </div>
  </el-card>
</template>

<style scoped>
.user-table-card {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
  overflow: hidden;
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
}

.user-table-card :deep(.el-card__header) {
  flex: 0 0 auto;
}

.user-table-card :deep(.el-card__body) {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-height: 0;
  overflow: hidden;
}

.user-table-card__table-wrap {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.user-table-card__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
}

.user-table-card__title {
  margin: var(--space-0);
  color: var(--color-text-primary);
  font-size: var(--font-size-lg);
}

.user-table-card__hint {
  margin: var(--space-2) var(--space-0) var(--space-0);
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
}

.user-table-card__query {
  flex: 0 0 auto;
  margin-bottom: var(--space-2);
}

.user-table-card__keyword-input {
  width: 210px;
}

.user-table-card__status-select {
  width: 140px;
}

.user-table-card__roles {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-1);
}

.user-table-card__empty-role {
  color: var(--color-text-placeholder);
  font-size: var(--font-size-xs);
}

.user-table-card__error {
  flex: 0 0 auto;
  margin-bottom: var(--space-3);
}

.user-table-card__pagination {
  display: flex;
  flex: 0 0 auto;
  justify-content: flex-end;
  margin-top: var(--space-4);
}
</style>
