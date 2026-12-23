<!-- 文件说明：角色列表卡片组件，负责对应业务区域的展示和交互。 -->

<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteRole, listRoles } from '@/api/role.api'
import { useDict } from '@/composables/useDict'
import type { Role } from '@/types/role.types'
import { ADMIN_ACTION_PERMISSIONS as FP } from '@/constants/permissions'
import { dateTimeColumnFormatter } from '@/utils/time'

/**
 * 角色列表卡片（契约 8.5）：同时展示功能角色与岗位型数据角色；
 * 更新、启停、继承与互斥由详情区的治理卡片完成。
 */
const props = defineProps<{
  reloadSignal: number
}>()

const emit = defineEmits<{ detail: [roleId: number]; create: [] }>()

const { dictLabel, roleTypeOptions } = useDict()

const roles = ref<Role[]>([])
const loading = ref(false)
const error = ref<string | null>(null)
/** 加载角色。 */
async function loadRoles(): Promise<void> {
  loading.value = true
  error.value = null
  try {
    roles.value = await listRoles()
  } catch (caught) {
    error.value = caught instanceof Error ? caught.message : '角色列表加载失败'
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void loadRoles()
})

watch(
  () => props.reloadSignal,
  () => void loadRoles(),
)

/** 打开详情。 */
function openDetail(row: unknown): void {
  emit('detail', (row as Role).id)
}

/**
 * 删除角色前进行二次确认，删除成功后刷新列表。
 */
async function removeRole(row: unknown): Promise<void> {
  const role = row as Role
  try {
    await ElMessageBox.confirm(
      `确认删除角色“${role.roleName}”吗？删除后不可恢复。`,
      '删除角色',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' },
    )
  } catch {
    return
  }
  try {
    await deleteRole(role.id)
    ElMessage.success('角色已删除')
    await loadRoles()
  } catch (caught) {
    ElMessage.error(caught instanceof Error ? caught.message : '角色删除失败')
  }
}

defineExpose({ reload: loadRoles })
</script>

<template>
  <!-- 视觉组件（契约 9.1-3）：承载「角色列表」这一块视觉区域 -->
  <el-card class="role-list-card" shadow="never">
    <template #header>
      <div class="role-list-card__header">
        <div>
          <h2 class="role-list-card__title">角色列表</h2>
          <p class="role-list-card__hint">全量 {{ roles.length }} 个 · 点击“详情”查看角色</p>
        </div>
        <el-button v-perm="FP.ROLE_CREATE" type="primary" :icon="Plus" @click="emit('create')">新建角色</el-button>
      </div>
    </template>

    <el-alert
      v-if="error"
      class="role-list-card__error"
      type="error"
      :title="error"
      :closable="false"
      show-icon
    >
      <el-button size="small" type="primary" @click="loadRoles">重试</el-button>
    </el-alert>
    <div v-else class="role-list-card__table-wrap">
    <el-table v-loading="loading" :data="roles" height="100%" class="role-list-card__table">
      <el-table-column prop="roleName" label="角色名称" min-width="150" />
      <el-table-column label="类型" min-width="120">
        <template #default="{ row }">
          <el-tag type="primary" effect="light">
            {{ dictLabel(roleTypeOptions, row.roleType) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="描述" min-width="200" show-overflow-tooltip>
        <template #default="{ row }">{{ row.description ?? '—' }}</template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" min-width="160" :formatter="dateTimeColumnFormatter" />
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row)">
            详情
          </el-button>
          <el-button v-perm="FP.ROLE_UPDATE" link type="danger" @click="removeRole(row)">
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    </div>
  </el-card>
</template>

<style scoped>
.role-list-card {
  display: flex;
  flex: 1 1 auto;
  flex-direction: column;
  height: 100%;
  min-height: 0;
  overflow: hidden;
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
}

.role-list-card :deep(.el-card__header) {
  flex: 0 0 auto;
}

.role-list-card :deep(.el-card__body) {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-height: 0;
  overflow: hidden;
}

.role-list-card__table-wrap {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.role-list-card__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
}

.role-list-card__title {
  margin: var(--space-0);
  color: var(--color-text-primary);
  font-size: var(--font-size-lg);
}

.role-list-card__hint {
  margin: var(--space-2) var(--space-0) var(--space-0);
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
}

.role-list-card__error {
  margin-bottom: var(--space-3);
}
</style>
