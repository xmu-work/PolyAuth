/* 文件说明：声明 ApiPermissionLookup 领域仓储端口，为业务层提供领域对象存取能力。 */

package com.polyauth.service.ddd.domain.repository;

/**
 * API 到功能权限的映射事实。
 *
 * @param permissionId 映射权限 ID；未映射时为空
 */
public record ApiPermissionLookup(Long permissionId) {
}
