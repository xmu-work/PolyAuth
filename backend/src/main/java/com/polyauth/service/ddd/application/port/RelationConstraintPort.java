/* 文件说明：声明 RelationConstraintPort 应用端口，以隔离业务用例与具体外部实现。 */

package com.polyauth.service.ddd.application.port;

import com.polyauth.service.functional.constraint.ConstraintFact;

import java.util.List;

/**
 * DDD 应用层访问关系约束事实的端口。
 *
 * <p>端口只暴露函数式约束类型，domain/application 不依赖 JPA 或 JDBC 实现。
 */
public interface RelationConstraintPort {

    /**
     * 查询全部由新约束表管理的约束。
     */
    List<ConstraintFact> findAll();

    /**
     * 保存一条新约束。
     */
    ConstraintFact create(ConstraintFact fact, Long operatorId);

    /**
     * 删除一条约束。
     */
    void delete(Long constraintId);
}
