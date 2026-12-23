<!-- 文件说明：角色约束卡片组件，负责对应业务区域的展示和交互。 -->

<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { createConstraint, deleteConstraint, listConstraints } from '@/api/constraint.api'
import { listRoles } from '@/api/role.api'
import { RelationConstraint } from '@/domain/constraint/RelationConstraint'
import {
  CONSTRAINT_TYPE_LABELS,
  RELATION_SCOPE_LABELS,
  parseItemIds,
  validateConstraintDefinition,
} from '@/functional/constraint/constraintEvaluator'
import type {
  ConstraintType,
  RelationConstraint as RelationConstraintData,
  RelationScope,
} from '@/types/constraint.types'
import type { Role } from '@/types/role.types'

/**
 * RBAC2 关系约束管理：基数、互斥、共现。
 *
 * <p>展示层通过 RelationConstraint 领域对象读取约束；合法性判断与描述
 * 由 functional/constraint 下的纯函数完成。
 */
const props = defineProps<{ roleId: number | null }>()
const emit = defineEmits<{ updated: [] }>()

const constraints = ref<RelationConstraintData[]>([])
const roles = ref<Role[]>([])
const peerRoleId = ref<number | undefined>(undefined)
const loading = ref(false)
const submitting = ref(false)

const form = reactive<{
  constraintType: ConstraintType
  relationScope: RelationScope
  subjectId?: number
  itemIdsText: string
  minCount?: number
  maxCount?: number
  description: string
}>({
  constraintType: 'CARDINALITY',
  relationScope: 'USER_ROLE',
  subjectId: undefined,
  itemIdsText: '',
  minCount: undefined,
  maxCount: undefined,
  description: '',
})

const views = computed(() => constraints.value.map(RelationConstraint.from))
const roleNameMap = computed(() => new Map(roles.value.map((role) => [role.id, role.roleName])))

/** 将角色 ID 渲染为“角色「名称」”，避免在界面暴露数字代号。 */
function roleLabel(roleId: number): string {
  const name = roleNameMap.value.get(roleId)
  return name ? `角色「${name}」` : '未知角色'
}

/** 约束成员的可读名称：用户-角色域使用角色名称，角色-权限域使用权限标识。 */
function memberLabel(row: unknown): string {
  const view = row as RelationConstraint
  if (view.itemIds.length === 0) {
    return '—'
  }
  return view.itemIds
    .map((id) => (view.scope === 'USER_ROLE' ? roleLabel(id) : `权限#${id}`))
    .join(' / ')
}

/** 约束描述优先展示用户自定义内容；旧版自动描述中的数字 ID 转换为角色名称。 */
function descriptionLabel(row: unknown): string {
  const view = row as RelationConstraint
  const raw = view.rawDescription
  if (view.scope === 'USER_ROLE' && (view.type === 'MUTEX' || view.type === 'COEXISTENCE')) {
    const legacyAuto = !raw || /^(互斥|共现)[：:]\s*角色\s*\d+/.test(raw)
    if (legacyAuto) {
      const members = view.itemIds.map(roleLabel).join(' 与 ')
      const suffix = view.type === 'MUTEX' ? ' 不能同时持有' : ' 必须同时持有'
      return `${view.typeLabel}：${members}${suffix}`
    }
  }
  return view.description
}
const peerRoles = computed(() => roles.value.filter((role) => role.id !== props.roleId))

const typeOptions = Object.entries(CONSTRAINT_TYPE_LABELS).map(([value, label]) => ({
  value: value as ConstraintType,
  label,
}))
const scopeOptions = Object.entries(RELATION_SCOPE_LABELS).map(([value, label]) => ({
  value: value as RelationScope,
  label,
}))

watch(
  () => props.roleId,
  () => {
    void load()
  },
  { immediate: true },
)

/** 按当前查询或分页条件加载数据，并同步加载与错误状态。 */
async function load(): Promise<void> {
  loading.value = true
  try {
    const [constraintList, roleList] = await Promise.all([listConstraints(), listRoles()])
    constraints.value = constraintList
    roles.value = roleList
  } finally {
    loading.value = false
  }
}

/** 处理当前表单的提交，并协调校验、请求和结果通知。 */
async function submit(): Promise<void> {
  const itemIds = form.constraintType === 'CARDINALITY'
    ? []
    : parseItemIds(form.itemIdsText)
  const error = validateConstraintDefinition({
    constraintType: form.constraintType,
    relationScope: form.relationScope,
    itemIds,
    minCount: form.minCount,
    maxCount: form.maxCount,
  })
  if (error) {
    ElMessage.error(error)
    return
  }
  submitting.value = true
  try {
    await createConstraint({
      constraintType: form.constraintType,
      relationScope: form.relationScope,
      subjectId: form.subjectId,
      itemIds,
      minCount: form.minCount,
      maxCount: form.maxCount,
      description: form.description || undefined,
    })
    ElMessage.success('约束已创建')
    resetForm()
    await load()
    emit('updated')
  } finally {
    submitting.value = false
  }
}

/** 封装 quickBind 对应的辅助计算、转换或状态操作。 */
async function quickBind(type: 'MUTEX' | 'COEXISTENCE'): Promise<void> {
  if (!props.roleId || !peerRoleId.value) {
    ElMessage.warning('请先选择对端角色')
    return
  }
  submitting.value = true
  try {
    const memberDescription = `${roleLabel(props.roleId)} 与 ${roleLabel(peerRoleId.value)}`
    await createConstraint({
      constraintType: type,
      relationScope: 'USER_ROLE',
      itemIds: [props.roleId, peerRoleId.value],
      description: `${CONSTRAINT_TYPE_LABELS[type]}：${memberDescription}${type === 'MUTEX' ? ' 不能同时持有' : ' 必须同时持有'}`,
    })
    ElMessage.success('约束已创建')
    peerRoleId.value = undefined
    await load()
    emit('updated')
  } finally {
    submitting.value = false
  }
}

/** 移除目标对象或解除对应关系。 */
async function remove(row: unknown): Promise<void> {
  const view = row as RelationConstraint
  if (!view.canDelete) {
    ElMessage.warning('历史互斥数据请在原互斥面板中维护')
    return
  }
  submitting.value = true
  try {
    await deleteConstraint(view.id)
    ElMessage.success('约束已删除')
    await load()
    emit('updated')
  } finally {
    submitting.value = false
  }
}

/** 重置表单。 */
function resetForm(): void {
  form.constraintType = 'CARDINALITY'
  form.relationScope = 'USER_ROLE'
  form.subjectId = undefined
  form.itemIdsText = ''
  form.minCount = undefined
  form.maxCount = undefined
  form.description = ''
}
</script>

<template>
  <el-card v-loading="loading" class="constraint-card" shadow="never">
    <template #header>
      <div class="constraint-card__header">
        <div>
          <h3 class="constraint-card__title">RBAC2 关系约束</h3>
          <p class="constraint-card__hint">
            基数限制数量，互斥禁止同时持有，共现要求成对出现；新增类型只需扩展后端规则 Bean。
          </p>
        </div>
      </div>
    </template>

    <el-table :data="views" size="small" max-height="320" class="constraint-card__table">
      <el-table-column label="类型" width="90">
        <template #default="{ row }">
          <el-tag size="small">{{ row.typeLabel }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="关系域" width="110">
        <template #default="{ row }">{{ row.scopeLabel }}</template>
      </el-table-column>
      <el-table-column label="主体" width="90">
        <template #default="{ row }">{{ row.subjectLabel }}</template>
      </el-table-column>
      <el-table-column label="成员" min-width="140">
        <template #default="{ row }">
          {{ memberLabel(row) }}
        </template>
      </el-table-column>
      <el-table-column label="基数" width="100">
        <template #default="{ row }">{{ row.cardinalityLabel }}</template>
      </el-table-column>
      <el-table-column label="描述" min-width="200">
        <template #default="{ row }">{{ descriptionLabel(row) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="90" fixed="right">
        <template #default="{ row }">
          <el-button
            link
            type="danger"
            :disabled="!row.canDelete || submitting"
            @click="remove(row)"
          >
            删除
          </el-button>
        </template>
      </el-table-column>
      <template #empty>
        <el-empty description="暂无关系约束" :image-size="64" />
      </template>
    </el-table>

    <div class="constraint-card__quick">
      <span class="constraint-card__section-title">针对当前角色快速添加</span>
      <el-select
        v-model="peerRoleId"
        clearable
        filterable
        placeholder="选择对端角色"
        class="constraint-card__peer"
      >
        <el-option
          v-for="role in peerRoles"
          :key="role.id"
          :label="role.roleName"
          :value="role.id"
        />
      </el-select>
      <el-button :disabled="submitting" @click="quickBind('MUTEX')">添加互斥</el-button>
      <el-button :disabled="submitting" @click="quickBind('COEXISTENCE')">添加共现</el-button>
    </div>

    <el-form label-width="96px" class="constraint-card__form">
      <el-form-item label="约束类型">
        <el-select v-model="form.constraintType" class="constraint-card__field">
          <el-option
            v-for="option in typeOptions"
            :key="option.value"
            :label="option.label"
            :value="option.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="关系域">
        <el-select v-model="form.relationScope" class="constraint-card__field">
          <el-option
            v-for="option in scopeOptions"
            :key="option.value"
            :label="option.label"
            :value="option.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="主体 ID">
        <el-input-number
          v-model="form.subjectId"
          :min="1"
          :controls="false"
          placeholder="留空表示全部主体"
          class="constraint-card__field"
        />
      </el-form-item>
      <el-form-item label="成员 ID">
        <el-input
          v-model="form.itemIdsText"
          :disabled="form.constraintType === 'CARDINALITY'"
          placeholder="逗号分隔，例如 3,4"
          class="constraint-card__field"
        />
      </el-form-item>
      <el-form-item label="基数下限">
        <el-input-number
          v-model="form.minCount"
          :min="0"
          :controls="false"
          class="constraint-card__field"
        />
      </el-form-item>
      <el-form-item label="基数上限">
        <el-input-number
          v-model="form.maxCount"
          :min="0"
          :controls="false"
          class="constraint-card__field"
        />
      </el-form-item>
      <el-form-item label="描述">
        <el-input
          v-model="form.description"
          maxlength="255"
          placeholder="可选"
          class="constraint-card__field"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="submitting" @click="submit">新建约束</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<style scoped>
.constraint-card {
  width: 100%;
}

.constraint-card__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
}

.constraint-card__title {
  margin: 0;
  font-size: var(--font-size-lg);
}

.constraint-card__hint {
  margin: var(--space-1) 0 0;
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
}

.constraint-card__table {
  margin-bottom: var(--space-4);
}

.constraint-card__quick {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-3);
  margin-bottom: var(--space-4);
  background: var(--color-fill-light);
  border-radius: var(--radius-md);
}

.constraint-card__section-title {
  font-weight: 600;
}

.constraint-card__peer {
  width: 220px;
}

.constraint-card__form {
  display: grid;
  grid-template-columns: repeat(2, minmax(260px, 1fr));
  gap: var(--space-2) var(--space-4);
}

.constraint-card__field {
  width: 100%;
}
</style>
