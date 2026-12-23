/* 文件说明：RelationConstraintStore 属于基础设施实现，负责RelationConstraintStore相关能力并隔离外部技术细节。 */

package com.polyauth.infrastructure.persistence.constraint;

import com.polyauth.service.functional.constraint.ConstraintFact;
import com.polyauth.service.functional.constraint.RelationScope;

import java.util.List;

/**
 * 关系约束存储端口。
 *
 * <p>结构化后端与 DDD 后端共用同一份约束事实表，避免约束语义出现两套实现；
 * 写入与删除分别由各范式的应用服务编排。
 */
public interface RelationConstraintStore {

    /**
     * 加载指定关系域的全部约束事实（含历史角色互斥表）。
     */
    List<ConstraintFact> loadFacts(RelationScope scope);

    /**
     * 查询全部由新约束表管理的约束。
     */
    List<ConstraintFact> findAll();

    /**
     * 保存一条新约束并返回带主键的事实。
     */
    ConstraintFact create(ConstraintFact fact, Long operatorId);

    /**
     * 删除新约束表中的一条约束。
     */
    void delete(Long constraintId);
}
