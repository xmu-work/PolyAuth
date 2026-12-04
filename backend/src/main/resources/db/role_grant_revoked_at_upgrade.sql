-- 为已有数据库补齐角色授权撤销时间列，可重复执行。
SET @role_grant_revoked_at_ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'iam_user_role'
          AND column_name = 'revoked_at'
    ),
    'SELECT ''iam_user_role.revoked_at 已存在'' AS migration_status',
    'ALTER TABLE iam_user_role ADD COLUMN revoked_at DATETIME NULL COMMENT ''撤销时间'' AFTER expire_time'
);

PREPARE role_grant_revoked_at_upgrade FROM @role_grant_revoked_at_ddl;
EXECUTE role_grant_revoked_at_upgrade;
DEALLOCATE PREPARE role_grant_revoked_at_upgrade;
