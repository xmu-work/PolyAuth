-- ============================================================
-- RBAC2 约束 / BCrypt / HMAC 签名 / 审计日志升级脚本
-- MySQL 8.0+；在既有 iam_platform 数据库执行一次即可。
-- 新安装直接执行 schema.sql + seed.sql，无需本文件。
-- ============================================================

SET NAMES utf8mb4;

-- 1. 幂等补列：签名列与 DDD 授权回收时间
DELIMITER $$

DROP PROCEDURE IF EXISTS add_column_if_missing$$
CREATE PROCEDURE add_column_if_missing(
    IN target_table VARCHAR(64),
    IN target_column VARCHAR(64),
    IN column_definition VARCHAR(255))
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = target_table
          AND column_name = target_column) THEN
        SET @ddl = CONCAT('ALTER TABLE ', target_table, ' ADD COLUMN ',
                          target_column, ' ', column_definition);
        PREPARE statement FROM @ddl;
        EXECUTE statement;
        DEALLOCATE PREPARE statement;
    END IF;
END$$

DELIMITER ;

CALL add_column_if_missing('iam_user', 'signature',
    'VARCHAR(64) NULL COMMENT ''用户信息 HMAC-SHA256 完整性签名''');
CALL add_column_if_missing('iam_user_role', 'revoked_at',
    'DATETIME NULL COMMENT ''回收时间''');
CALL add_column_if_missing('iam_user_role', 'signature',
    'VARCHAR(64) NULL COMMENT ''用户-角色关系 HMAC-SHA256 完整性签名''');
CALL add_column_if_missing('iam_role_permission', 'signature',
    'VARCHAR(64) NULL COMMENT ''角色-权限关系 HMAC-SHA256 完整性签名''');

DROP PROCEDURE IF EXISTS add_column_if_missing;

-- 2. RBAC2 关系约束表
CREATE TABLE IF NOT EXISTS iam_relation_constraint (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    constraint_type VARCHAR(16)  NOT NULL,
    relation_scope  VARCHAR(24)  NOT NULL,
    subject_id      BIGINT       NULL,
    min_count       INT          NULL,
    max_count       INT          NULL,
    enabled         TINYINT      NOT NULL DEFAULT 1,
    description     VARCHAR(255) NULL,
    created_by      BIGINT       NULL,
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_constraint_scope (relation_scope),
    KEY idx_constraint_subject (subject_id),
    CONSTRAINT chk_constraint_type CHECK (
        constraint_type IN ('CARDINALITY', 'MUTEX', 'COEXISTENCE')),
    CONSTRAINT chk_constraint_scope CHECK (
        relation_scope IN ('USER_ROLE', 'ROLE_PERMISSION')),
    CONSTRAINT chk_constraint_count CHECK (
        (constraint_type <> 'CARDINALITY')
        OR (min_count IS NOT NULL OR max_count IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='RBAC2 关系约束';

CREATE TABLE IF NOT EXISTS iam_relation_constraint_item (
    id            BIGINT NOT NULL AUTO_INCREMENT,
    constraint_id BIGINT NOT NULL,
    item_id       BIGINT NOT NULL,
    item_order    INT    NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_constraint_item (constraint_id, item_id),
    KEY idx_constraint_item_ref (item_id),
    CONSTRAINT fk_constraint_item FOREIGN KEY (constraint_id)
        REFERENCES iam_relation_constraint (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='关系约束成员';

-- 3. 约束管理功能权限与 API 登记
INSERT IGNORE INTO iam_permission
    (id, system_id, parent_id, permission_code, permission_name, permission_type,
     route_path, action, sort_no, status, is_deleted)
VALUES
(20040, 1, 10004, 'ROLE_CONSTRAINT_MANAGE', '管理 RBAC2 关系约束',
 'BUTTON', NULL, 'ALL', 7, 'ACTIVE', 0);

INSERT IGNORE INTO iam_api
    (id, system_id, permission_id, api_code, api_name, api_path, http_method,
     status, is_deleted)
VALUES
(30046, 1, 10004, 'ROLE_CONSTRAINT_LIST',   '查询关系约束', '/constraints', 'GET', 'ACTIVE', 0),
(30047, 1, 20040, 'ROLE_CONSTRAINT_CREATE', '新建关系约束', '/constraints', 'POST', 'ACTIVE', 0),
(30048, 1, 20040, 'ROLE_CONSTRAINT_DELETE', '删除关系约束', '/constraints/{constraintId}', 'DELETE', 'ACTIVE', 0);

INSERT IGNORE INTO iam_role_permission (role_id, permission_id, allowed_action)
VALUES (1, 20040, 'ALL');

-- 4. 全局基数示例
INSERT IGNORE INTO iam_relation_constraint
    (id, constraint_type, relation_scope, subject_id, min_count, max_count,
     enabled, description)
VALUES
(1, 'CARDINALITY', 'USER_ROLE', NULL, NULL, 8, 1, '单个用户最多持有 8 个角色'),
(2, 'CARDINALITY', 'ROLE_PERMISSION', NULL, NULL, 200, 1, '单个角色最多绑定 200 个前端权限');
