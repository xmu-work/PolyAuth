import { computed, ref } from 'vue'
import { readWorkspaceValue, writeWorkspaceValue } from '@/utils/workspaceStorage'

export interface WorkspacePanel {
  id: string
  label: string
}

interface WorkspaceViewerState {
  selectedPanelId: string
  maximizedPanelId: string | null
  zoomByPanel: Record<string, number>
}

const MINIMUM_ZOOM = 0.85
const MAXIMUM_ZOOM = 1.35
const ZOOM_STEP = 0.05

export function useWorkspaceViewer(storageKey: string, panels: readonly WorkspacePanel[]) {
  const fallbackPanelId = panels[0]?.id ?? ''
  const fallbackState: WorkspaceViewerState = {
    selectedPanelId: fallbackPanelId,
    maximizedPanelId: null,
    zoomByPanel: Object.fromEntries(panels.map((panel) => [panel.id, 1])),
  }
  const restored = readWorkspaceValue<Partial<WorkspaceViewerState> | null>(storageKey, null)
  const saved =
    restored !== null && typeof restored === 'object'
      ? restored
      : ({} as Partial<WorkspaceViewerState>)
  const validSelectedPanelId = panels.some((panel) => panel.id === saved.selectedPanelId)
    ? (saved.selectedPanelId as string)
    : fallbackPanelId
  const restoredZoom = Object.fromEntries(
    panels.map((panel) => [
      panel.id,
      normalizeZoom(saved.zoomByPanel?.[panel.id] ?? fallbackState.zoomByPanel[panel.id]),
    ]),
  )
  const restoredMaximizedPanelId = panels.some((panel) => panel.id === saved.maximizedPanelId)
    ? (saved.maximizedPanelId as string)
    : null

  const selectedPanelId = ref(validSelectedPanelId)
  const maximizedPanelId = ref<string | null>(restoredMaximizedPanelId)
  const zoomByPanel = ref<Record<string, number>>(restoredZoom)

  const selectedPanel = computed(
    () => panels.find((panel) => panel.id === selectedPanelId.value) ?? panels[0],
  )
  const selectedZoom = computed(() => zoomByPanel.value[selectedPanelId.value] ?? 1)
  const isSelectedMaximized = computed(
    () => maximizedPanelId.value === selectedPanelId.value && maximizedPanelId.value !== null,
  )

  function persist(): void {
    writeWorkspaceValue(storageKey, {
      selectedPanelId: selectedPanelId.value,
      maximizedPanelId: maximizedPanelId.value,
      zoomByPanel: zoomByPanel.value,
    } satisfies WorkspaceViewerState)
  }

  function selectPanel(panelId: string): void {
    if (!panels.some((panel) => panel.id === panelId)) {
      return
    }
    selectedPanelId.value = panelId
    persist()
  }

  function setZoom(panelId: string, value: number): void {
    zoomByPanel.value = {
      ...zoomByPanel.value,
      [panelId]: normalizeZoom(value),
    }
    persist()
  }

  function zoomIn(): void {
    setZoom(selectedPanelId.value, selectedZoom.value + ZOOM_STEP)
  }

  function zoomOut(): void {
    setZoom(selectedPanelId.value, selectedZoom.value - ZOOM_STEP)
  }

  function resetSelected(): void {
    setZoom(selectedPanelId.value, 1)
    if (maximizedPanelId.value === selectedPanelId.value) {
      maximizedPanelId.value = null
      persist()
    }
  }

  function toggleMaximize(panelId = selectedPanelId.value): void {
    if (!panels.some((panel) => panel.id === panelId)) {
      return
    }
    selectedPanelId.value = panelId
    maximizedPanelId.value = maximizedPanelId.value === panelId ? null : panelId
    persist()
  }

  function resetAll(): void {
    selectedPanelId.value = fallbackPanelId
    maximizedPanelId.value = null
    zoomByPanel.value = { ...fallbackState.zoomByPanel }
    persist()
  }

  return {
    selectedPanelId,
    selectedPanel,
    selectedZoom,
    maximizedPanelId,
    isSelectedMaximized,
    zoomByPanel,
    selectPanel,
    zoomIn,
    zoomOut,
    resetSelected,
    toggleMaximize,
    resetAll,
  }
}

function normalizeZoom(value: number): number {
  if (!Number.isFinite(value)) {
    return 1
  }
  const clamped = Math.min(Math.max(value, MINIMUM_ZOOM), MAXIMUM_ZOOM)
  return Math.round(clamped * 20) / 20
}
