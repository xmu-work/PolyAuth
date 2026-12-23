<!-- 文件说明：ApiMapping卡片组件，负责对应业务区域的展示和交互。 -->

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  bindApiToPermission,
  getPermissionApis,
  listApis,
  unbindApiFromPermission,
} from '@/api/system.api'
import { ADMIN_ACTION_PERMISSIONS as FP } from '@/constants/permissions'
import type { Api, Permission } from '@/types/system.types'

const props = defineProps<{
  systemId: number | null
  permission: Permission | null
  reloadSignal?: number
}>()

const emit = defineEmits<{ changed: [] }>()

const loading = ref(false)
const submitting = ref(false)
const mappedApis = ref<Api[]>([])
const systemApis = ref<Api[]>([])
const selectedApiId = ref<number | undefined>(undefined)

const availableApis = computed(() =>
  systemApis.value.filter(
    (api) => api.permissionId == null && api.isDeleted === 0 && api.status === 'ACTIVE',
  ),
)

/** 封装 methodType 对应的辅助计算、转换或状态操作。 */
function methodType(method: string): 'success' | 'primary' | 'warning' | 'danger' | 'info' {
  if (method === 'GET') return 'success'
  if (method === 'POST') return 'primary'
  if (method === 'PUT' || method === 'PATCH') return 'warning'
  if (method === 'DELETE') return 'danger'
  return 'info'
}

watch(
  () => [props.systemId, props.permission?.id, props.reloadSignal] as const,
  () => void load(),
  { immediate: true },
)

/** 按当前查询或分页条件加载数据，并同步加载与错误状态。 */
async function load(): Promise<void> {
  selectedApiId.value = undefined
  if (props.systemId === null) {
    mappedApis.value = []
    systemApis.value = []
    return
  }
  loading.value = true
  try {
    const [apis, mapped] = await Promise.all([
      listApis(props.systemId),
      props.permission === null ? Promise.resolve([]) : getPermissionApis(props.permission.id),
    ])
    systemApis.value = apis
    mappedApis.value = mapped
  } finally {
    loading.value = false
  }
}

/** 绑定选择接口。 */
async function bindSelectedApi(): Promise<void> {
  if (props.permission === null || selectedApiId.value === undefined) {
    return
  }
  submitting.value = true
  try {
    await bindApiToPermission(props.permission.id, selectedApiId.value)
    ElMessage.success('API 映射已建立')
    await load()
    emit('changed')
  } finally {
    submitting.value = false
  }
}

/** 解绑并返回处理结果。 */
async function unbind(api: Api): Promise<void> {
  if (props.permission === null) {
    return
  }
  try {
    await ElMessageBox.confirm(
      `解除「${api.apiName}」与当前权限的映射？解除后该 API 默认拒绝访问。`,
      '解除 API 映射',
      {
        confirmButtonText: '解除映射',
        cancelButtonText: '取消',
        type: 'warning',
      },
    )
  } catch {
    return
  }

  submitting.value = true
  try {
    await unbindApiFromPermission(props.permission.id, api.id)
    ElMessage.success('API 映射已解除')
    await load()
    emit('changed')
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <el-card v-loading="loading" class="api-mapping-card" shadow="never">
    <template #header>
      <div class="api-mapping-card__header">
        <div>
          <h2 class="api-mapping-card__title">API 映射</h2>
          <p class="api-mapping-card__hint">
            {{ permission ? `当前权限：${permission.permissionName}` : '先在权限树中选择一个菜单或按钮' }}
          </p>
        </div>
        <div v-if="permission" class="api-mapping-card__counts">
          <el-tag size="small" type="success" effect="light">
            已映射 {{ mappedApis.length }}
          </el-tag>
          <el-tag
            v-if="availableApis.length > 0"
            size="small"
            type="warning"
            effect="light"
          >
            未映射 {{ availableApis.length }}
          </el-tag>
        </div>
      </div>
    </template>

    <el-empty v-if="permission === null" description="请选择权限后管理 API 映射" :image-size="90" />
    <template v-else>
      <el-alert
        v-if="availableApis.length > 0"
        class="api-mapping-card__alert"
        type="warning"
        :closable="false"
        show-icon
        :title="`当前系统还有 ${availableApis.length} 个 API 未映射权限，未映射 API 默认拒绝访问`"
      />

      <div class="api-mapping-card__toolbar">
        <el-select
          v-model="selectedApiId"
          data-testid="api-select"
          filterable
          clearable
          placeholder="选择未映射的 API"
          class="api-mapping-card__select"
        >
          <el-option
            v-for="api in availableApis"
            :key="api.id"
            :label="`${api.httpMethod} ${api.apiPath} · ${api.apiName}`"
            :value="api.id"
          />
        </el-select>
        <el-button
          v-perm="FP.API_PERMISSION_BIND"
          data-testid="map-api"
          type="primary"
          :loading="submitting"
          :disabled="selectedApiId === undefined"
          @click="bindSelectedApi"
        >
          建立映射
        </el-button>
      </div>

      <div v-if="mappedApis.length === 0" class="api-mapping-card__empty">
        <el-empty description="当前权限尚未映射 API" :image-size="72" />
      </div>
      <div v-else class="api-mapping-card__list">
        <div v-for="api in mappedApis" :key="api.id" class="api-mapping-card__row">
          <el-tag
            class="api-mapping-card__method"
            :type="methodType(api.httpMethod)"
            effect="dark"
          >
            {{ api.httpMethod }}
          </el-tag>
          <div class="api-mapping-card__api">
            <span class="api-mapping-card__api-name">{{ api.apiName }}</span>
            <code class="api-mapping-card__api-path">{{ api.apiPath }}</code>
          </div>
          <el-button
            v-perm="FP.API_PERMISSION_UNBIND"
            data-testid="unbind-api"
            link
            type="danger"
            :loading="submitting"
            @click="unbind(api)"
          >
            解除映射
          </el-button>
        </div>
      </div>
    </template>
  </el-card>
</template>

<style scoped>
.api-mapping-card {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
  overflow: hidden;
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
}

.api-mapping-card :deep(.el-card__header) {
  flex: 0 0 auto;
}

.api-mapping-card :deep(.el-card__body) {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-height: 0;
  overflow: hidden;
}

.api-mapping-card__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
}

.api-mapping-card__counts {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}

.api-mapping-card__title {
  margin: var(--space-0);
  color: var(--color-text-primary);
  font-size: var(--font-size-lg);
}

.api-mapping-card__hint {
  margin: var(--space-1) var(--space-0) var(--space-0);
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
}

.api-mapping-card__alert {
  margin-bottom: var(--space-3);
}

.api-mapping-card__toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  margin-bottom: var(--space-4);
}

.api-mapping-card__select {
  flex: 1;
  min-width: 180px;
}

.api-mapping-card__empty {
  padding: var(--space-4) var(--space-0);
}

.api-mapping-card__list {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: var(--space-2);
  min-height: 0;
  overflow-y: auto;
  overscroll-behavior: contain;
  padding-right: var(--space-1);
  scrollbar-color: var(--color-border-base) transparent;
  scrollbar-width: thin;
}

.api-mapping-card__row {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3);
  border: var(--border-width-base) solid var(--color-border-light);
  border-radius: var(--radius-lg);
  background: var(--color-bg-card);
  transition: border-color 0.15s ease, background 0.15s ease;
}

.api-mapping-card__row:hover {
  border-color: var(--color-primary-light-8);
  background: var(--color-bg-hover);
}

.api-mapping-card__method {
  flex: 0 0 auto;
  min-width: 64px;
  text-align: center;
}

.api-mapping-card__api {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}

.api-mapping-card__api-name {
  overflow: hidden;
  color: var(--color-text-primary);
  font-size: var(--font-size-base);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.api-mapping-card__api-path {
  overflow: hidden;
  color: var(--color-text-placeholder);
  font-size: var(--font-size-xs);
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
