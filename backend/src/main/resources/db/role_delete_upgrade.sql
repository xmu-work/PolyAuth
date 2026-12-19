-- ============================================================
-- 角色删除（软删除）API 登记升级脚本
-- MySQL 8.0+；在既有 iam_platform 数据库执行一次，可重复执行。
-- 删除角色沿用“修改角色与继承”(ROLE_UPDATE) 权限，避免新增权限主键在各环境不一致。
-- ============================================================

SET NAMES utf8mb4;

-- 删除角色接口登记，映射到 ROLE_UPDATE 权限。
-- iam_api 主键由自增分配，避免与课程系统升级脚本已占用的 API 主键冲突。
INSERT INTO iam_api
    (system_id, permission_id, api_code, api_name, api_path, http_method,
     status, is_deleted)
SELECT 1, p.id, 'ROLE_DELETE', '删除角色', '/roles/{roleId}', 'DELETE', 'ACTIVE', 0
FROM iam_permission p
WHERE p.system_id = 1
  AND p.permission_code = 'ROLE_UPDATE'
  AND p.is_deleted = 0
  AND NOT EXISTS (
      SELECT 1 FROM iam_api a
      WHERE a.api_path = '/roles/{roleId}' AND a.http_method = 'DELETE'
  );
