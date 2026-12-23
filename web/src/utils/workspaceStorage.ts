/* 文件说明：workspaceStorage工具模块，集中实现可复用且与页面解耦的处理逻辑。 */

const WORKSPACE_STORAGE_PREFIX = 'iam.workspace.'

/** 获取存储密钥。 */
function getStorageKey(key: string): string {
  return `${WORKSPACE_STORAGE_PREFIX}${key}`
}

/** 读取目标数据并返回给调用方。 */
export function readWorkspaceValue<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(getStorageKey(key))
    return raw === null ? fallback : (JSON.parse(raw) as T)
  } catch {
    return fallback
  }
}

/** 把目标内容写入指定存储位置。 */
export function writeWorkspaceValue<T>(key: string, value: T): void {
  try {
    localStorage.setItem(getStorageKey(key), JSON.stringify(value))
  } catch {
    // 隐私模式或存储空间不足时仍保留本次会话内的布局调整。
  }
}

/** 移除目标对象或解除对应关系。 */
export function removeWorkspaceValue(key: string): void {
  try {
    localStorage.removeItem(getStorageKey(key))
  } catch {
    // 无法访问浏览器存储时无需中断页面交互。
  }
}
