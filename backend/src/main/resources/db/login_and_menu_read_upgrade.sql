-- ============================================================
-- 增量升级脚本（幂等）：
-- 1. 补齐管理后台与课程系统的独立登录权限（ADMIN_LOGIN / COURSE_LOGIN）
-- 2. 将只读查询 API 归并至对应菜单权限
-- 3. 归正角色授权按钮到角色管理菜单下，并软删除多余的纯查询按钮权限
-- ============================================================

SET NAMES utf8mb4;
SET time_zone = '+08:00';

-- 1. 补齐系统登录权限与课程管理菜单
INSERT IGNORE INTO iam_permission
    (id, system_id, parent_id, permission_code, permission_name, permission_type, route_path, action, sort_no, status, is_deleted)
VALUES
(10000, 1, NULL, 'ADMIN_LOGIN',  '登录管理后台',         'MENU', NULL,       'ALL',  0, 'ACTIVE', 0),
(40000, 2, NULL, 'COURSE_LOGIN', '登录课程项目管理系统', 'MENU', NULL,       'ALL',  0, 'ACTIVE', 0),
(40002, 2, NULL, 'MENU_COURSE',  '课程管理',             'MENU', '/courses', 'VIEW', 1, 'ACTIVE', 0);

-- 课程系统添加教师按钮归属课程管理菜单
UPDATE iam_permission SET parent_id = 40002 WHERE id = 40001 AND parent_id IS NULL;

-- 角色授权/取消授权归属角色管理菜单（10004）
UPDATE iam_permission SET parent_id = 10004 WHERE id IN (20015, 20016);

-- 2. 将只读查询 API 归并至对应菜单权限
UPDATE iam_api SET permission_id = 10002 WHERE id IN (30026, 30028, 30029);
UPDATE iam_api SET permission_id = 10003 WHERE id IN (30001, 30003);
UPDATE iam_api SET permission_id = 10004 WHERE id IN (30005, 30007, 30025, 30038);
UPDATE iam_api SET permission_id = 10005 WHERE id IN (30010, 30011);
UPDATE iam_api SET permission_id = 10006 WHERE id IN (30012, 30014, 30016, 30018, 30019, 30022);
UPDATE iam_api SET permission_id = 10008 WHERE id IN (30031, 30044);

-- 3. 软删除已被菜单权限吸收的多余纯查询按钮权限
UPDATE iam_permission
SET is_deleted = 1
WHERE id IN (
    20001, 20003, 20005, 20007, 20010,
    20011, 20017, 20018, 20020, 20021,
    20023, 20024, 20027, 20028, 20029
);

DELETE FROM iam_role_permission
WHERE permission_id IN (
    20001, 20003, 20005, 20007, 20010,
    20011, 20017, 20018, 20020, 20021,
    20023, 20024, 20027, 20028, 20029
);

-- 4. 为超级管理员与课程系统基线角色补授登录权限
INSERT IGNORE INTO iam_role_permission (role_id, permission_id, allowed_action)
VALUES
(1,  10000, 'ALL'),
(12, 40000, 'ALL'),
(12, 40002, 'VIEW'),
(13, 40000, 'ALL'),
(14, 40000, 'ALL');
