<script setup lang="ts">
import { onMounted, ref } from 'vue'
import {
  loadFullOrgTree,
  type OrgTreeNodeWithChildren,
} from '@/composables/useOrgTree'

/** 组织树选择器：与组织树使用同一套完整加载与排序规则（部门置顶、叶子优先） */
const model = defineModel<number | undefined>()

const treeData = ref<OrgTreeNodeWithChildren[]>([])
const loading = ref(false)

onMounted(async () => {
  loading.value = true
  try {
    treeData.value = await loadFullOrgTree()
  } catch {
    treeData.value = []
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <el-tree-select
    v-model="model"
    node-key="id"
    check-strictly
    filterable
    :loading="loading"
    :data="treeData"
    :props="{ label: 'orgName', children: 'children' }"
    placeholder="请选择组织"
    clearable
    style="width: 100%"
  />
</template>
