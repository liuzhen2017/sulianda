-- ------------------------------------------------------------------
-- 只对客户角色隐藏“仓库管理”菜单组（2026-12-02 已在生产执行）
--
-- 背景：生产上只有两个角色：admin（仓库人员）和“普通角色”(role_id=2，客户)。
--      客户原本通过“仓库管理 -> 订单”自己下单，改为扫码入库流程后不再需要，
--      所以把客户角色在旧菜单上的绑定全部移除，只保留“我的包裹”(9550/9551)。
--      admin 不受影响（userId=1 拥有全部权限）。
--
-- 执行前已备份整张表：/root/sulianda-deploy/backup-role-menu-20261202.sql
-- 回滚：用该备份文件还原 sys_role_menu 即可
--      mysql ... warehouse < /root/sulianda-deploy/backup-role-menu-20261202.sql
-- ------------------------------------------------------------------

SELECT COUNT(*) AS before_total FROM sys_role_menu WHERE role_id = 2;

DELETE FROM sys_role_menu WHERE role_id = 2 AND menu_id NOT IN (9550, 9551);

SELECT ROW_COUNT() AS removed_bindings;   -- 生产上实际移除 37 条

SELECT rm.menu_id, m.menu_name, m.menu_type
FROM sys_role_menu rm JOIN sys_menu m ON m.menu_id = rm.menu_id
WHERE rm.role_id = 2 ORDER BY rm.menu_id;  -- 应只剩 我的包裹 / 我的包裹查询
