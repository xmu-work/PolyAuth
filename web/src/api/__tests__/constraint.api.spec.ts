/* 文件说明：自动化测试：验证约束接口模块的交互、分支和边界行为。 */

import { afterEach, describe, expect, it } from 'vitest'
import type { InternalAxiosRequestConfig } from 'axios'
import request from '@/utils/request'
import {
  createConstraint,
  deleteConstraint,
  listConstraints,
} from '@/api/constraint.api'

const originalAdapter = request.defaults.adapter

afterEach(() => {
  request.defaults.adapter = originalAdapter
})

/** 构造测试用接口响应并交给断言。 */
function respond(config: InternalAxiosRequestConfig, data: unknown) {
  return {
    data: { code: 0, message: 'success', data, timestamp: '2026-12-13T10:00:00' },
    status: 200,
    statusText: 'OK',
    headers: {},
    config,
  }
}

describe('RBAC2 关系约束 API', () => {
  it('按关系域查询约束', async () => {
    const requests: InternalAxiosRequestConfig[] = []
    request.defaults.adapter = async (config) => {
      requests.push(config)
      return respond(config, [
        {
          constraintId: 1,
          constraintType: 'CARDINALITY',
          relationScope: 'USER_ROLE',
          subjectId: null,
          itemIds: [],
          minCount: null,
          maxCount: 8,
          enabled: true,
          description: '单个用户最多持有 8 个角色',
        },
      ])
    }

    const result = await listConstraints('USER_ROLE')

    expect(result[0]?.maxCount).toBe(8)
    expect(requests[0]?.method).toBe('get')
    expect(requests[0]?.url).toBe('/constraints')
    expect(requests[0]?.params).toEqual({ scope: 'USER_ROLE' })
  })

  it('新建约束使用 JSON 请求体', async () => {
    const requests: InternalAxiosRequestConfig[] = []
    request.defaults.adapter = async (config) => {
      requests.push(config)
      return respond(config, {
        constraintId: 9,
        constraintType: 'COEXISTENCE',
        relationScope: 'USER_ROLE',
        subjectId: null,
        itemIds: [3, 4],
        minCount: null,
        maxCount: null,
        enabled: true,
        description: null,
      })
    }

    const result = await createConstraint({
      constraintType: 'COEXISTENCE',
      relationScope: 'USER_ROLE',
      itemIds: [3, 4],
    })

    expect(result.constraintId).toBe(9)
    expect(requests[0]?.method).toBe('post')
    expect(requests[0]?.url).toBe('/constraints')
    expect(JSON.parse(String(requests[0]?.data))).toMatchObject({
      constraintType: 'COEXISTENCE',
      relationScope: 'USER_ROLE',
      itemIds: [3, 4],
    })
  })

  it('删除约束使用路径参数', async () => {
    const requests: InternalAxiosRequestConfig[] = []
    request.defaults.adapter = async (config) => {
      requests.push(config)
      return respond(config, null)
    }

    await deleteConstraint(9)

    expect(requests[0]?.method).toBe('delete')
    expect(requests[0]?.url).toBe('/constraints/9')
  })
})
