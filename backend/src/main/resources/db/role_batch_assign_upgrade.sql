-- ============================================================
-- 批量授予用户角色 API 登记升级脚本（可重复执行）
-- MySQL 8.0+；在既有 iam_platform 数据库执行一次即可。
-- ============================================================

SET NAMES utf8mb4;

INSERT INTO iam_api
    (system_id, permission_id, api_code, api_name, api_path, http_method,
     status, is_deleted)
SELECT 1, p.id, 'ROLE_ASSIGN_BATCH', '批量分配用户角色', '/roles/assignments', 'POST', 'ACTIVE', 0
FROM iam_permission p
WHERE p.system_id = 1
  AND p.permission_code = 'ROLE_ASSIGN'
  AND p.is_deleted = 0
  AND NOT EXISTS (
      SELECT 1 FROM iam_api a
      WHERE a.api_path = '/roles/assignments' AND a.http_method = 'POST'
  );
