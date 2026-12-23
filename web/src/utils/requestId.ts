/* 文件说明：请求标识工具模块，集中实现可复用且与页面解耦的处理逻辑。 */

/**
 * 请求标识工具（契约 4.3）
 * X-Request-Id：与后端日志关联（后端 RequestIdFilter 写入 MDC 并回写响应头）
 * Idempotency-Key：写请求幂等键；跨重试复用同一 Key 时后端返回首次成功响应
 */
import { v4 as uuidv4 } from 'uuid'

/** 封装 newRequestId 对应的辅助计算、转换或状态操作。 */
export function newRequestId(): string {
  return uuidv4()
}

/** 封装 newIdempotencyKey 对应的辅助计算、转换或状态操作。 */
export function newIdempotencyKey(): string {
  return uuidv4()
}
