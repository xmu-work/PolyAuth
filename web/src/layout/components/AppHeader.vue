<!-- 文件说明：AppHeader 组件，负责对应界面的展示、状态和用户交互。 -->

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Expand, Fold, Lock, SwitchButton } from '@element-plus/icons-vue'
import { resetAccessState } from '@/router/access'
import { useAppStore } from '@/stores/app.store'
import { useAuthStore } from '@/stores/auth.store'
import ChangePasswordDialog from './ChangePasswordDialog.vue'

const router = useRouter()
const appStore = useAppStore()
const authStore = useAuthStore()
const changePasswordVisible = ref(false)

const displayName = computed(() => authStore.displayName || '当前用户')

/** 通知后端注销当前会话并清理本地登录状态。 */
async function logout(): Promise<void> {
  try {
    await ElMessageBox.confirm('确定退出当前账号吗？', '退出登录', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }

  try {
    await authStore.logout()
  } catch {
    ElMessage.warning('服务端登出失败，本地会话已清除')
  } finally {
    resetAccessState()
    appStore.resetTabs()
    await router.replace('/login')
  }
}

/** 处理密码变更。 */
async function handlePasswordChanged(): Promise<void> {
  authStore.clearSession()
  resetAccessState()
  appStore.resetTabs()
  await router.replace({
    name: 'LoginPage',
    query: { reason: '密码已修改，请使用新密码重新登录' },
  })
}
</script>

<template>
  <div class="app-header">
    <div class="app-header__left">
      <el-button
        class="app-header__collapse"
        text
        :aria-label="appStore.sidebarCollapsed ? '展开侧边栏' : '收起侧边栏'"
        @click="appStore.toggleSidebar"
      >
        <el-icon :size="20">
          <Expand v-if="appStore.sidebarCollapsed" />
          <Fold v-else />
        </el-icon>
      </el-button>
    </div>

    <div class="app-header__right">
      <div class="app-header__user">
        <span class="app-header__avatar">{{ displayName.slice(0, 1) }}</span>
        <span class="app-header__name">{{ displayName }}</span>
      </div>
      <el-button
        data-testid="open-change-password"
        text
        :icon="Lock"
        @click="changePasswordVisible = true"
      >
        修改密码
      </el-button>
      <el-button text :icon="SwitchButton" @click="logout">退出</el-button>
    </div>
  </div>
  <ChangePasswordDialog
    v-model="changePasswordVisible"
    @success="handlePasswordChanged"
  />
</template>

<style scoped>
.app-header {
  display: flex;
  height: 100%;
  align-items: center;
  justify-content: space-between;
  padding: var(--space-0) var(--space-6);
  border-bottom: var(--border-width-base) solid var(--color-border-light);
  background: var(--color-bg-card);
  box-shadow: var(--shadow-header);
}

.app-header__left,
.app-header__right,
.app-header__user {
  display: flex;
  align-items: center;
}

.app-header__left {
  gap: var(--space-2);
  min-width: 0;
}

.app-header__right {
  gap: var(--space-4);
}

.app-header__user {
  gap: var(--space-2);
}

.app-header__avatar {
  display: grid;
  width: var(--space-8);
  height: var(--space-8);
  place-items: center;
  border-radius: var(--radius-round);
  color: var(--color-primary);
  font-weight: 600;
  background: var(--color-primary-light-9);
}

.app-header__name {
  max-width: var(--layout-sidebar-width);
  overflow: hidden;
  color: var(--color-text-regular);
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
