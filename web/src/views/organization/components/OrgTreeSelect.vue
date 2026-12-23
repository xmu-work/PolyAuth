<!-- 文件说明：OrgTreeSelect 组件，负责对应界面的展示、状态和用户交互。 -->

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
    const tree = await loadFullOrgTree()
    // 下拉直接展示总公司下的各组织，不把总公司自身作为可选项
    treeData.value = tree.flatMap((root) => root.children)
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
