-- ------------------------------------------------------------------
-- 新增“客户”角色（2026-12-05 已在生产执行，role_id=3）
--
-- 背景：生产上客户用的是“普通角色”(role_id=2)，名字不直观，新建一个专门给客户用的角色。
-- 权限与“普通角色”保持一致：只有「我的包裹」(9550 菜单 + 9551 查询按钮)，
--      客户登录后只能看到自己的包裹（接口按当前登录人过滤）。
-- 可重复执行：同名角色已存在时不再新增，只补菜单绑定。
--
-- 执行前已备份：/root/sulianda-deploy/backup-role-20261205.sql（sys_role + sys_role_menu）
-- 给用户分配：系统管理 -> 用户管理 -> 更多 -> 分配角色（或见文件末尾的 SQL）
-- 回滚：
--      DELETE FROM sys_role_menu WHERE role_id = 3;
--      DELETE FROM sys_user_role WHERE role_id = 3;
--      DELETE FROM sys_role      WHERE role_id = 3;
-- ------------------------------------------------------------------

SET @role_name := '客户';
SET @role_key  := 'customer';

-- 已存在的同名（未删除）角色；套一层派生表，避免 MySQL 1093
SET @role_id := (SELECT role_id FROM (SELECT role_id FROM sys_role WHERE role_name = @role_name AND del_flag = '0' ORDER BY role_id LIMIT 1) t);

INSERT INTO sys_role (role_name, role_key, role_sort, data_scope, menu_check_strictly, dept_check_strictly, status, del_flag, create_by, create_time, remark)
SELECT @role_name, @role_key, 3, '1', 1, 1, '0', '0', 'admin', NOW(), '客户端角色：只能查看自己的包裹（我的包裹）'
FROM DUAL
WHERE @role_id IS NULL;

SET @role_id := COALESCE(@role_id, LAST_INSERT_ID());

-- 菜单绑定：我的包裹
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT @role_id, m.menu_id
FROM sys_menu m
WHERE m.menu_id IN (9550, 9551)
  AND NOT EXISTS (SELECT 1 FROM (SELECT role_id, menu_id FROM sys_role_menu) x WHERE x.role_id = @role_id AND x.menu_id = m.menu_id);

-- 执行后检查：
SELECT @role_id AS role_id, role_name, role_key, role_sort, data_scope, status FROM sys_role WHERE role_id = @role_id;   -- 客户 / customer / 3 / 1 / 0
SELECT rm.menu_id, m.menu_name, m.menu_type, m.perms FROM sys_role_menu rm JOIN sys_menu m ON m.menu_id = rm.menu_id WHERE rm.role_id = @role_id ORDER BY rm.menu_id;   -- 9550 我的包裹 C order:package:list；9551 我的包裹查询 F order:package:query

-- 把某个用户改成客户角色（把 @uid 换成 user_id；用户重新登录后生效）：
-- SET @uid := 2;
-- DELETE FROM sys_user_role WHERE user_id = @uid;
-- INSERT INTO sys_user_role (user_id, role_id) VALUES (@uid, @role_id);
