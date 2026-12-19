const WORKSPACE_STORAGE_PREFIX = 'iam.workspace.'

function getStorageKey(key: string): string {
  return `${WORKSPACE_STORAGE_PREFIX}${key}`
}

export function readWorkspaceValue<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(getStorageKey(key))
    return raw === null ? fallback : (JSON.parse(raw) as T)
  } catch {
    return fallback
  }
}

export function writeWorkspaceValue<T>(key: string, value: T): void {
  try {
    localStorage.setItem(getStorageKey(key), JSON.stringify(value))
  } catch {
    // 隐私模式或存储空间不足时仍保留本次会话内的布局调整。
  }
}

export function removeWorkspaceValue(key: string): void {
  try {
    localStorage.removeItem(getStorageKey(key))
  } catch {
    // 无法访问浏览器存储时无需中断页面交互。
  }
}
