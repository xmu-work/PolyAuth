package com.polyauth.service.ddd.domain.repository;

import com.polyauth.service.ddd.domain.model.Role;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 角色聚合仓储端口。
 */
public interface RoleRepository {

    Optional<Role> findById(Long roleId);

    Optional<Role> findByCode(String roleCode);

    List<Role> findAll();

    Role save(Role role);

    /**
     * 软删除角色并释放其继承边。
     */
    void delete(Long roleId, Long operatorId, LocalDateTime now);
}
