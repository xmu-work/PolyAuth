/* 文件说明：useOrg组合式函数，封装该业务域可复用的状态与交互逻辑。 */

import { ref } from 'vue'
import { getOrg, getOrgChildren, getOrgTree } from '@/api/org.api'
import type { Org } from '@/types/org.types'

/** el-tree 懒加载/拖拽回调所需的最小节点结构（避免引 element-plus 内部 Node 类型） */
export interface TreeNodeLike {
  level: number
  data: Partial<OrgTreeNode>
  parent?: TreeNodeLike | null
  isLeaf?: boolean
  loaded?: boolean
  childNodes?: TreeNodeLike[]
}

export type OrgTreeNode = Omit<Org, 'children'>

export type OrgTreeNodeWithChildren = OrgTreeNode & {
  children: OrgTreeNodeWithChildren[]
}

/**
 * 一次性加载完整组织树：先取顶层，再按 rootId 取各子树并本地组装。
 * 非懒加载模式下叶子节点可正确判定，不显示空的展开箭头。
 */
export async function loadFullOrgTree(): Promise<OrgTreeNodeWithChildren[]> {
  const roots = await getOrgTree()
  if (roots.length === 0) {
    return []
  }
  const subtrees = await Promise.all(roots.map((root) => getOrgTree(root.id)))

  /** 构建树。 */
  const buildTree = (flat: Org[]): OrgTreeNodeWithChildren[] => {
    const nodeById = new Map<number, OrgTreeNodeWithChildren>()
    for (const org of flat) {
      nodeById.set(org.id, { ...stripChildren(org), children: [] })
    }
    const treeRoots: OrgTreeNodeWithChildren[] = []
    for (const node of nodeById.values()) {
      const parent = node.parentId === null || node.parentId === undefined
        ? undefined
        : nodeById.get(node.parentId)
      if (parent) {
        parent.children.push(node)
      } else {
        treeRoots.push(node)
      }
    }
    /** 排序节点。 */
    const sortNodes = (nodes: OrgTreeNodeWithChildren[]): void => {
      // 部门类节点置顶；同级中无子节点的叶子节点优先；再按 sortNo、id 排序
      /** 封装 typeRank 对应的辅助计算、转换或状态操作。 */
      const typeRank = (node: OrgTreeNodeWithChildren): number =>
        node.orgType === 'DEPT' ? 0 : 1
      nodes.sort((a, b) => {
        const aLeaf = a.children.length === 0 ? 0 : 1
        const bLeaf = b.children.length === 0 ? 0 : 1
        return typeRank(a) - typeRank(b) || aLeaf - bLeaf || a.sortNo - b.sortNo || a.id - b.id
      })
      nodes.forEach((node) => sortNodes(node.children))
    }
    sortNodes(treeRoots)
    return treeRoots
  }

  return subtrees.flatMap(buildTree)
}

/** 复制组织树节点时去除仅用于展示的 children 字段。 */
export function stripChildren(org: Org): OrgTreeNode {
  return {
    id: org.id,
    parentId: org.parentId,
    ancestors: org.ancestors,
    orgCode: org.orgCode,
    orgName: org.orgName,
    orgType: org.orgType,
    orgLevel: org.orgLevel,
    sortNo: org.sortNo,
    status: org.status,
    isDeleted: org.isDeleted,
    createdAt: org.createdAt,
    updatedAt: org.updatedAt,
  }
}

/**
 * 组织树懒加载共享逻辑：根层走 GET /organizations，其余走 children 端点。
 * 组织管理树、组织筛选树、组织选择器共用。
 */
export function useOrgLazyLoad(handlers?: {
  onRootLoaded?: (count: number) => void
  onRootError?: (message: string) => void
}) {
  /** 加载目标数据并返回给调用方。 */
  async function loadChildren(
    node: TreeNodeLike,
    resolve: (nodes: OrgTreeNode[]) => void,
  ): Promise<void> {
    try {
      const parentId = node.data.id
      const isRootLevel = node.level === 0 || parentId === undefined
      const list = isRootLevel ? await getOrgTree() : await getOrgChildren(parentId)
      if (isRootLevel) {
        handlers?.onRootLoaded?.(list.length)
      }
      resolve(list.map(stripChildren))
    } catch (caught) {
      if (node.level === 0) {
        handlers?.onRootError?.(caught instanceof Error ? caught.message : '组织树加载失败')
      }
      resolve([])
    }
  }

  return { loadChildren }
}

/** 组织 ID → 组织名按需解析缓存（表格/详情展示组织名，接口只回 orgId） */
export function useOrgNames() {
  const names = ref<Record<number, string>>({})

  /** 解析当前用户或资源对应的有效结果。 */
  async function resolve(orgIds: Array<number | null | undefined>): Promise<void> {
    const missing = Array.from(
      new Set(
        orgIds.filter((id): id is number => id !== null && id !== undefined && !(id in names.value)),
      ),
    )
    if (missing.length === 0) {
      return
    }
    await Promise.all(
      missing.map(async (id) => {
        try {
          const org = await getOrg(id)
          names.value = { ...names.value, [id]: org.orgName }
        } catch {
          // 单个组织名解析失败不阻断列表展示，占位显示 #id
        }
      }),
    )
  }

  /** 封装 nameOf 对应的辅助计算、转换或状态操作。 */
  function nameOf(orgId: number | null | undefined): string {
    if (orgId === null || orgId === undefined) {
      return '—'
    }
    return names.value[orgId] ?? `#${orgId}`
  }

  return { names, resolve, nameOf }
}
