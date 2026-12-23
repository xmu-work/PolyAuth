<!-- 文件说明：ApiRegister卡片组件，负责对应业务区域的展示和交互。 -->

<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage } from 'element-plus'
import { createApi } from '@/api/system.api'
import { ADMIN_ACTION_PERMISSIONS as FP } from '@/constants/permissions'
import { toFieldErrors } from '@/utils/formErrors'
import type { System } from '@/types/system.types'

const props = defineProps<{
  systems: System[]
  selectedSystemId?: number | null
  embedded?: boolean
}>()
const emit = defineEmits<{ created: [] }>()
const formRef = ref<FormInstance>()
const submitting = ref(false)
const serverErrors = ref<Record<string, string>>({})
const form = reactive({
  systemId: undefined as number | undefined,
  apiCode: '',
  apiName: '',
  apiPath: '',
  httpMethod: 'GET',
})

watch(
  () => props.selectedSystemId,
  (systemId) => {
    if (systemId !== null && systemId !== undefined) {
      form.systemId = systemId
    }
  },
  { immediate: true },
)

const rules: FormRules = {
  systemId: [{ required: true, message: '请选择所属系统', trigger: 'change' }],
  apiCode: [{ required: true, message: '请输入 API 编码', trigger: 'blur' }],
  apiName: [{ required: true, message: '请输入 API 名称', trigger: 'blur' }],
  apiPath: [{ required: true, message: '请输入 Controller 映射模板', trigger: 'blur' }],
  httpMethod: [{ required: true, message: '请选择 HTTP 方法', trigger: 'change' }],
}

/** 处理当前表单的提交，并协调校验、请求和结果通知。 */
async function submit(): Promise<void> {
  const valid = await formRef.value?.validate().then(() => true).catch(() => false)
  if (!valid) return
  submitting.value = true
  serverErrors.value = {}
  try {
    await createApi({
      systemId: form.systemId as number,
      apiCode: form.apiCode.trim(),
      apiName: form.apiName.trim(),
      apiPath: form.apiPath.trim(),
      httpMethod: form.httpMethod,
    })
    ElMessage.success(`API「${form.apiName.trim()}」登记成功`)
    form.apiCode = ''
    form.apiName = ''
    form.apiPath = ''
    formRef.value?.clearValidate()
    emit('created')
  } catch (error) {
    serverErrors.value = toFieldErrors(error)
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <el-card
    class="api-register-card"
    :class="{ 'api-register-card--embedded': embedded }"
    shadow="never"
  >
    <template v-if="!embedded" #header>
      <div>
        <h2 class="api-register-card__title">后端 API</h2>
        <p class="api-register-card__hint">API 独立登记，再归属到菜单/按钮权限；未映射 API 默认拒绝</p>
      </div>
    </template>
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
      <el-form-item label="所属系统" prop="systemId">
        <el-select
          v-model="form.systemId"
          data-testid="api-system-select"
          :disabled="selectedSystemId !== null && selectedSystemId !== undefined"
          placeholder="请选择系统"
          style="width: 100%"
        >
          <el-option v-for="item in props.systems" :key="item.id" :label="item.systemName" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="API 编码" prop="apiCode" :error="serverErrors.apiCode">
        <el-input
          v-model="form.apiCode"
          data-testid="api-code"
          maxlength="64"
          placeholder="如 CONTRACT_EXPORT"
        />
      </el-form-item>
      <el-form-item label="API 名称" prop="apiName" :error="serverErrors.apiName">
        <el-input
          v-model="form.apiName"
          data-testid="api-name"
          maxlength="128"
          placeholder="如 导出合同"
        />
      </el-form-item>
      <el-form-item label="Controller 映射模板" prop="apiPath" :error="serverErrors.apiPath">
        <el-input
          v-model="form.apiPath"
          data-testid="api-path"
          maxlength="255"
          placeholder="如 /contracts/{contractId}"
        />
      </el-form-item>
      <el-form-item label="HTTP 方法" prop="httpMethod">
        <el-select v-model="form.httpMethod" style="width: 100%">
          <el-option v-for="method in ['GET', 'POST', 'PUT', 'DELETE', 'PATCH']" :key="method" :label="method" :value="method" />
        </el-select>
      </el-form-item>
      <el-button
        v-perm="FP.API_CREATE"
        data-testid="create-api"
        type="primary"
        :loading="submitting"
        style="width: 100%"
        @click="submit"
      >
        登记 API
      </el-button>
    </el-form>
  </el-card>
</template>

<style scoped>
.api-register-card { border-radius: var(--radius-lg); box-shadow: var(--shadow-card); }
.api-register-card--embedded { border: none; box-shadow: none; background: transparent; }
.api-register-card--embedded :deep(.el-card__body) { padding: var(--space-0); }
.api-register-card__title { margin: var(--space-0); color: var(--color-text-primary); font-size: var(--font-size-lg); }
.api-register-card__hint { margin: var(--space-2) var(--space-0) var(--space-0); color: var(--color-text-secondary); font-size: var(--font-size-sm); }
</style>
