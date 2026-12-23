/* 文件说明：JpaRoleRepositoryAdapter 将业务端口适配到对应实现，并完成边界数据转换。 */

package com.polyauth.infrastructure.persistence.ddd.adapter;

import com.polyauth.infrastructure.persistence.ddd.entity.RoleEntity;
import com.polyauth.infrastructure.persistence.ddd.entity.RoleParentEntity;
import com.polyauth.infrastructure.persistence.ddd.mapper.RoleMapper;
import com.polyauth.infrastructure.persistence.ddd.repository.RoleJpaRepository;
import com.polyauth.infrastructure.persistence.ddd.repository.RoleParentJpaRepository;
import com.polyauth.service.ddd.domain.model.Role;
import com.polyauth.service.ddd.domain.repository.RoleRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 角色领域端口的关系数据库适配器，负责同步多继承边。
 */
@Repository
@ConditionalOnProperty(name = "app.backend-strategy", havingValue = "ddd")
public class JpaRoleRepositoryAdapter implements RoleRepository {

    private final RoleJpaRepository repository;
    private final RoleParentJpaRepository parentRepository;

    /**
     * 注入角色与继承边 Spring Data Repository。
     */
    public JpaRoleRepositoryAdapter(RoleJpaRepository repository,
                                    RoleParentJpaRepository parentRepository) {
        this.repository = repository;
        this.parentRepository = parentRepository;
    }

    /**
     * 查找符合条件的业务对象。
     */
    @Override
    public Optional<Role> findById(Long roleId) {
        return repository.findById(roleId)
                .filter(entity -> entity.getIsDeleted() == 0)
                .map(entity -> RoleMapper.toDomain(entity, parentIdsOf(entity)));
    }

    /**
     * 查找符合条件的业务对象。
     */
    @Override
    public Optional<Role> findByCode(String roleCode) {
        return repository.findByRoleCodeAndIsDeleted(roleCode, 0)
                .map(entity -> RoleMapper.toDomain(entity, parentIdsOf(entity)));
    }

    /**
     * 查找全部。
     */
    @Override
    public List<Role> findAll() {
        List<RoleEntity> entities = repository.findByIsDeletedOrderByIdAsc(0);
        Map<Long, List<Long>> parents = parentIdsOf(entities);
        return entities.stream()
                .map(entity -> RoleMapper.toDomain(entity,
                        parents.getOrDefault(entity.getId(), legacyParentIds(entity))))
                .toList();
    }

    /**
     * 保存目标数据并返回持久化结果。
     */
    @Override
    @Transactional
    public Role save(Role role) {
        RoleEntity saved = repository.save(RoleMapper.toEntity(role));
        parentRepository.deleteByRoleId(saved.getId());
        parentRepository.flush();
        LocalDateTime now = LocalDateTime.now();
        List<RoleParentEntity> edges = role.parentIds().stream().map(parentId -> {
            RoleParentEntity edge = new RoleParentEntity();
            edge.setRoleId(saved.getId());
            edge.setParentId(parentId);
            edge.setCreatedAt(now);
            return edge;
        }).toList();
        if (!edges.isEmpty()) {
            parentRepository.saveAll(edges);
        }
        return RoleMapper.toDomain(saved, role.parentIds());
    }

    /**
     * 删除目标对象或解除对应关系。
     */
    @Override
    @Transactional
    public void delete(Long roleId, Long operatorId, LocalDateTime now) {
        RoleEntity entity = repository.findById(roleId).orElse(null);
        if (entity == null) {
            return;
        }
        entity.setIsDeleted(1);
        entity.setStatus("DISABLED");
        entity.setRoleCode(archivedRoleCode(entity.getRoleCode(), roleId));
        entity.setParentId(null);
        entity.setUpdatedAt(now);
        entity.setUpdatedBy(operatorId);
        repository.save(entity);
        parentRepository.deleteByRoleId(roleId);
        parentRepository.deleteByParentId(roleId);
    }

    /**
     * 生成删除后归档的角色编码，保留原始编码可读前缀并追加唯一后缀。
     */
    private String archivedRoleCode(String roleCode, Long roleId) {
        String suffix = "__DEL_" + roleId;
        String base = roleCode == null ? "" : roleCode;
        int maxBaseLength = Math.max(0, 64 - suffix.length());
        if (base.length() > maxBaseLength) {
            base = base.substring(0, maxBaseLength);
        }
        return base + suffix;
    }

    /**
     * 封装 parentIdsOf 对应的辅助计算、转换或状态操作。
     */
    private List<Long> parentIdsOf(RoleEntity entity) {
        List<Long> edges = parentRepository.findByRoleId(entity.getId()).stream()
                .map(RoleParentEntity::getParentId)
                .sorted()
                .toList();
        return edges.isEmpty() ? legacyParentIds(entity) : edges;
    }

    /**
     * 封装 parentIdsOf 对应的辅助计算、转换或状态操作。
     */
    private Map<Long, List<Long>> parentIdsOf(List<RoleEntity> entities) {
        if (entities.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<Long>> result = new HashMap<>();
        parentRepository.findByRoleIdIn(entities.stream().map(RoleEntity::getId).toList())
                .stream()
                .sorted(java.util.Comparator.comparing(RoleParentEntity::getRoleId)
                        .thenComparing(RoleParentEntity::getParentId))
                .forEach(edge -> result.computeIfAbsent(edge.getRoleId(), key -> new ArrayList<>())
                        .add(edge.getParentId()));
        return result;
    }

    /**
     * 封装 legacyParentIds 对应的辅助计算、转换或状态操作。
     */
    private List<Long> legacyParentIds(RoleEntity entity) {
        return entity.getParentId() == null ? List.of() : List.of(entity.getParentId());
    }
}
