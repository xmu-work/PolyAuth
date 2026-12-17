<script setup lang="ts">
import { computed, ref } from 'vue'
import { Plus, Refresh } from '@element-plus/icons-vue'
import SystemListCard from './components/SystemListCard.vue'
import SystemCreateDialog from './components/SystemCreateDialog.vue'
import PermissionTreeCard from './components/PermissionTreeCard.vue'
import PermissionRegisterCard from './components/PermissionRegisterCard.vue'
import ApiRegisterCard from './components/ApiRegisterCard.vue'
import ApiMappingCard from './components/ApiMappingCard.vue'
import { usePermissionCatalog } from '@/composables/usePermissionCatalog'
import { ADMIN_ACTION_PERMISSIONS as FP } from '@/constants/permissions'
import type { System } from '@/types/system.types'

/** 功能权限管理主页：系统 / 权限树 / API 目录 / 角色授权治理。 */
const systems = ref<System[]>([])
const listReloadSignal = ref(0)
const apiReloadSignal = ref(0)
const selectedPermissionId = ref<number | null>(null)
const createDialogVisible = ref(false)
const permissionDialogVisible = ref(false)
const apiDialogVisible = ref(false)
const {
  selectedSystemId,
  permissions,
  loading: permissionsLoading,
  error: permissionsError,
  selectSystem,
} = usePermissionCatalog()

const selectedPermission = computed(
  () => permissions.value.find((permission) => permission.id === selectedPermissionId.value) ?? null,
)

async function handleSystemsLoaded(list: System[]): Promise<void> {
  systems.value = list
  if (selectedSystemId.value === null && list[0]) {
    await selectSystem(list[0].id)
  }
}

function handleSystemCreated(): void {
  listReloadSignal.value += 1
}

async function handleSystemSelect(systemId: number): Promise<void> {
  if (selectedSystemId.value === systemId) {
    return
  }
  selectedPermissionId.value = null
  await selectSystem(systemId)
}

function reloadPermissions(): void {
  if (selectedSystemId.value !== null) {
    void selectSystem(selectedSystemId.value)
  }
}

function handleApiCreated(): void {
  apiReloadSignal.value += 1
}

function handlePermissionCreated(): void {
  permissionDialogVisible.value = false
  reloadPermissions()
  apiReloadSignal.value += 1
}

function handleApiRegistered(): void {
  apiDialogVisible.value = false
  apiReloadSignal.value += 1
}

function refreshAll(): void {
  listReloadSignal.value += 1
  apiReloadSignal.value += 1
  reloadPermissions()
}
</script>

<template>
  <div class="permission-page">
    <header class="permission-page__hero">
      <div class="permission-page__hero-copy">
        <span class="permission-page__eyebrow">权限治理</span>
        <h1 class="permission-page__title">功能权限</h1>
        <p class="permission-page__subtitle">
          统一维护接入系统、前端菜单/按钮权限树与后端 API 映射；未登记或未映射的接口默认拒绝。
        </p>
      </div>
      <div class="permission-page__hero-actions">
        <el-button :icon="Refresh" @click="refreshAll">刷新</el-button>
        <el-button
          v-perm="FP.PERMISSION_CREATE"
          :icon="Plus"
          plain
          type="primary"
          @click="permissionDialogVisible = true"
        >
          登记权限
        </el-button>
        <el-button
          v-perm="FP.API_CREATE"
          :icon="Plus"
          type="primary"
          @click="apiDialogVisible = true"
        >
          登记 API
        </el-button>
      </div>
    </header>

    <div class="permission-page__grid">
      <aside class="permission-page__sidebar">
        <SystemListCard
          :reload-signal="listReloadSignal"
          :selected-system-id="selectedSystemId"
          @create="createDialogVisible = true"
          @loaded="handleSystemsLoaded"
          @select="handleSystemSelect"
        />
      </aside>

      <section class="permission-page__tree">
        <PermissionTreeCard
          :system-id="selectedSystemId"
          :permissions="permissions"
          :selected-permission-id="selectedPermissionId"
          :loading="permissionsLoading"
          :error="permissionsError"
          @select="selectedPermissionId = $event"
        />
      </section>

      <section class="permission-page__mapping">
        <ApiMappingCard
          :system-id="selectedSystemId"
          :permission="selectedPermission"
          :reload-signal="apiReloadSignal"
          @changed="handleApiCreated"
        />
      </section>
    </div>

    <SystemCreateDialog v-model="createDialogVisible" @success="handleSystemCreated" />

    <el-dialog v-model="permissionDialogVisible" title="登记前端权限" width="620px" destroy-on-close>
      <PermissionRegisterCard
        embedded
        :systems="systems"
        :permissions="permissions"
        :selected-system-id="selectedSystemId"
        @created="handlePermissionCreated"
      />
    </el-dialog>

    <el-dialog v-model="apiDialogVisible" title="登记后端 API" width="620px" destroy-on-close>
      <ApiRegisterCard
        embedded
        :systems="systems"
        :selected-system-id="selectedSystemId"
        @created="handleApiRegistered"
      />
    </el-dialog>
  </div>
</template>

<style scoped>
.permission-page {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: var(--space-5);
  min-height: 0;
  overflow: hidden;
}

.permission-page__hero {
  flex: 0 0 auto;
}

.permission-page__hero {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
  padding: var(--space-5) var(--space-6);
  border: var(--border-width-base) solid var(--color-border-light);
  border-radius: var(--radius-xl);
  background:
    radial-gradient(circle at 100% 0%, var(--color-primary-light-9), transparent 42%),
    var(--color-bg-card);
  box-shadow: var(--shadow-card);
}

.permission-page__hero-copy {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  max-width: 760px;
}

.permission-page__eyebrow {
  color: var(--color-primary);
  font-size: var(--font-size-xs);
  font-weight: 600;
  letter-spacing: 0.12em;
}

.permission-page__title {
  margin: 0;
  color: var(--color-text-primary);
  font-size: var(--font-size-2xl);
  font-weight: 700;
}

.permission-page__subtitle {
  margin: 0;
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
  line-height: 1.7;
}

.permission-page__hero-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: var(--space-2);
}

.permission-page__grid {
  display: grid;
  flex: 1;
  grid-template-columns:
    minmax(230px, 0.68fr)
    minmax(420px, 1.28fr)
    minmax(360px, 1fr);
  grid-template-rows: minmax(0, 1fr);
  gap: var(--space-4);
  min-height: 0;
  align-items: stretch;
  overflow: hidden;
}

.permission-page__sidebar,
.permission-page__tree,
.permission-page__mapping {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
  overflow: hidden;
}

.permission-page__sidebar > *,
.permission-page__tree > *,
.permission-page__mapping > * {
  flex: 1;
  min-height: 0;
}

@media (width <= 1400px) {
  .permission-page__grid {
    grid-template-columns: minmax(240px, 0.8fr) minmax(0, 2fr);
    grid-template-rows: minmax(0, 1fr) minmax(0, 1fr);
  }

  .permission-page__mapping {
    grid-column: 1 / -1;
  }
}

@media (width <= 1080px) {
  .permission-page__grid {
    grid-template-columns: 1fr;
    grid-template-rows: repeat(3, minmax(0, 1fr));
  }

  .permission-page__mapping {
    grid-column: auto;
  }
}

@media (width <= 720px) {
  .permission-page__hero {
    flex-direction: column;
  }

  .permission-page__hero-actions {
    justify-content: flex-start;
  }
}
</style>
