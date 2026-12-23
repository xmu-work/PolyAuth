<!-- 文件说明：用户角色授权对话框组件，负责表单展示、校验和提交交互。 -->

<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Promotion } from '@element-plus/icons-vue'
import { grantRoles, listRoles, listUserRoles, revokeRole } from '@/api/role.api'
import { useDict } from '@/composables/useDict'
import { AccountStatus, GrantStatus, type GrantStatusCode } from '@/constants/enums'
import { ADMIN_ACTION_PERMISSIONS as FP } from '@/constants/permissions'
import { refreshAccessRoutes } from '@/router/access'
import { usePermissionStore } from '@/stores/permission.store'
import type { Role, UserRole } from '@/types/role.types'
import type { User } from '@/types/user.types'
import { formatDateTime } from '@/utils/time'

/** 用户管理内直接授予与回收角色对话框（收口用户视角授权体验） */
const props = defineProps<{
  user: User | null
}>()

const emit = defineEmits<{ changed: [] }>()
const visible = defineModel<boolean>({ default: false })

const permissionStore = usePermissionStore()
const { dictLabel, grantStatusOptions } = useDict()

const canAssign = computed(() => permissionStore.canAccess(FP.ROLE_ASSIGN))
const canRevoke = computed(() => permissionStore.canAccess(FP.ROLE_REVOKE))

const loading = ref(false)
const submitting = ref(false)
const revokingRoleId = ref<number | null>(null)
const error = ref<string | null>(null)
const roles = ref<Role[]>([])
const grants = ref<UserRole[]>([])

const form = reactive({
  roleIds: [] as number[],
  expireTime: '',
  grantReason: '',
})

const roleMap = computed(() => new Map(roles.value.map((role) => [role.id, role])))

/** 封装 displayStatus 对应的辅助计算、转换或状态操作。 */
function displayStatus(grant: UserRole): GrantStatusCode {
  if (
    grant.status === GrantStatus.ACTIVE
    && grant.expireTime
    && dayjs(grant.expireTime).isBefore(dayjs())
  ) {
    return GrantStatus.EXPIRED
  }
  return grant.status
}

const activeRoleIds = computed(
  () => new Set(grants.value.filter((g) => displayStatus(g) === GrantStatus.ACTIVE).map((g) => g.roleId)),
)

const rows = computed(() =>
  grants.value.map((grant) => ({
    ...grant,
    roleName: roleMap.value.get(grant.roleId)?.roleName ?? `角色 #${grant.roleId}`,
    displayStatus: displayStatus(grant),
  })),
)

const canGrantToUser = computed(
  () => Boolean(props.user && props.user.accountStatus === AccountStatus.NORMAL && canAssign.value),
)

watch(
  () => [visible.value, props.user?.id] as const,
  ([open]) => {
    if (!open) {
      return
    }
    form.roleIds = []
    form.expireTime = ''
    form.grantReason = ''
    void load()
  },
  { immediate: true },
)

/** 按当前查询或分页条件加载数据，并同步加载与错误状态。 */
async function load(): Promise<void> {
  if (!props.user) {
    grants.value = []
    return
  }
  const userId = props.user.id
  loading.value = true
  error.value = null
  try {
    const [roleList, userRoles] = await Promise.all([listRoles(), listUserRoles(userId)])
    if (props.user?.id !== userId) {
      return
    }
    roles.value = roleList.filter((role) => role.status === 'ACTIVE' && role.isDeleted === 0)
    grants.value = userRoles
  } catch (caught) {
    if (props.user?.id !== userId) {
      return
    }
    error.value = caught instanceof Error ? caught.message : '加载用户角色失败'
  } finally {
    if (props.user?.id === userId) {
      loading.value = false
    }
  }
}

/** 处理授权。 */
async function handleGrant(): Promise<void> {
  if (!props.user || form.roleIds.length === 0) {
    ElMessage.warning('请选择要授予的角色')
    return
  }
  const user = props.user
  const targetRoleIds = [...form.roleIds]
  const grantedNames: string[] = []
  submitting.value = true
  try {
    await grantRoles({
      userId: user.id,
      roleIds: targetRoleIds,
      expireTime: form.expireTime || undefined,
      grantReason: form.grantReason.trim() || '管理员分配角色',
    })
    grantedNames.push(
      ...targetRoleIds.map((roleId) => roleMap.value.get(roleId)?.roleName ?? `#${roleId}`),
    )
    ElMessage.success(
      `已将「${grantedNames.join('」「')}」授予「${user.realName}」`,
    )
    form.roleIds = []
    form.expireTime = ''
    form.grantReason = ''
  } finally {
    submitting.value = false
    if (grantedNames.length > 0) {
      await load()
      emit('changed')
      void refreshAccessRoutes(true)
    }
  }
}

/** 处理撤销。 */
async function handleRevoke(grant: UserRole): Promise<void> {
  if (!props.user) {
    return
  }
  const roleName = roleMap.value.get(grant.roleId)?.roleName ?? `角色 #${grant.roleId}`
  try {
    await ElMessageBox.confirm(
      `确认回收「${props.user.realName}（${props.user.userNo}）」的「${roleName}」角色？回收后该角色对应权限将立即失效。`,
      '回收角色',
      {
        confirmButtonText: '确认回收',
        cancelButtonText: '取消',
        type: 'warning',
      },
    )
  } catch {
    return
  }

  revokingRoleId.value = grant.roleId
  try {
    await revokeRole(props.user.id, grant.roleId)
    ElMessage.success(`已回收「${roleName}」角色`)
    await load()
    emit('changed')
    void refreshAccessRoutes(true)
  } finally {
    revokingRoleId.value = null
  }
}

/** 封装 asGrant 对应的辅助计算、转换或状态操作。 */
function asGrant(row: unknown): UserRole {
  return row as UserRole
}
</script>

<template>
  <el-dialog
    v-model="visible"
    :title="user ? `管理角色 · ${user.userNo} ${user.realName}` : '管理角色'"
    width="760px"
  >
    <el-alert
      v-if="user && user.accountStatus !== AccountStatus.NORMAL"
      class="user-role-dialog__alert"
      type="warning"
      :closable="false"
      show-icon
      title="该账号当前非正常状态，不可授予新角色；仍可查看和回收历史角色。"
    />

    <section v-if="canGrantToUser" class="user-role-dialog__grant">
      <h3 class="user-role-dialog__section-title">授予新角色</h3>
      <el-form inline label-position="top">
        <el-form-item label="角色（可多选）">
          <el-select
            v-model="form.roleIds"
            data-testid="grant-role-select"
            multiple
            collapse-tags
            collapse-tags-tooltip
            filterable
            placeholder="请选择角色，可多选"
            class="user-role-dialog__select"
          >
            <el-option
              v-for="role in roles"
              :key="role.id"
              :label="role.roleName"
              :value="role.id"
              :disabled="activeRoleIds.has(role.id)"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="到期时间（选填）">
          <el-date-picker
            v-model="form.expireTime"
            type="datetime"
            value-format="YYYY-MM-DDTHH:mm:ss"
            format="YYYY-MM-DD HH:mm:ss"
            placeholder="留空 = 长期"
            class="user-role-dialog__expire"
          />
        </el-form-item>
        <el-form-item label="授权原因（选填）">
          <el-input
            v-model="form.grantReason"
            data-testid="grant-reason-input"
            maxlength="200"
            placeholder="默认：管理员分配角色"
            class="user-role-dialog__reason"
          />
        </el-form-item>
        <el-form-item class="user-role-dialog__submit">
          <el-button
            data-testid="confirm-grant-role"
            type="primary"
            :icon="Promotion"
            :loading="submitting"
            @click="handleGrant"
          >
            授予
          </el-button>
        </el-form-item>
      </el-form>
    </section>

    <el-divider v-if="canGrantToUser" class="user-role-dialog__divider" />

    <section class="user-role-dialog__list">
      <h3 class="user-role-dialog__section-title">已有角色</h3>
      <el-alert
        v-if="error"
        class="user-role-dialog__alert"
        type="error"
        :title="error"
        :closable="false"
        show-icon
      />
      <el-table v-else v-loading="loading" :data="rows" size="small" border>
        <el-table-column prop="roleName" label="角色名称" min-width="140" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag
              size="small"
              :type="row.displayStatus === GrantStatus.ACTIVE ? 'success' : row.displayStatus === GrantStatus.EXPIRED ? 'warning' : 'info'"
              effect="light"
            >
              {{ dictLabel(grantStatusOptions, row.displayStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="有效期" min-width="180">
          <template #default="{ row }">
            {{ formatDateTime(row.effectiveTime, '立即生效') }} 至 {{ formatDateTime(row.expireTime, '长期') }}
          </template>
        </el-table-column>
        <el-table-column label="原因" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">{{ row.grantReason ?? '—' }}</template>
        </el-table-column>
        <el-table-column v-if="canRevoke" label="操作" width="84">
          <template #default="{ row }">
            <el-button
              v-if="row.status === GrantStatus.ACTIVE"
              :data-testid="`revoke-role-${row.roleId}`"
              link
              type="danger"
              :loading="revokingRoleId === row.roleId"
              @click="handleRevoke(asGrant(row))"
            >
              回收
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>
  </el-dialog>
</template>

<style scoped>
.user-role-dialog__alert {
  margin-bottom: var(--space-3);
}

.user-role-dialog__section-title {
  margin: var(--space-0) var(--space-0) var(--space-3);
  color: var(--color-text-primary);
  font-size: var(--font-size-base);
  font-weight: 600;
}

.user-role-dialog__select {
  width: 240px;
}

.user-role-dialog__expire {
  width: 190px;
}

.user-role-dialog__reason {
  width: 210px;
}

.user-role-dialog__submit {
  align-self: flex-end;
}

.user-role-dialog__divider {
  margin: var(--space-3) var(--space-0);
}
</style>
