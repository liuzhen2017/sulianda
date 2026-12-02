-- 回滚：扫码入库 / 装箱管理 模块（会删除包裹和箱的全部数据，请先备份）

DELETE FROM sys_role_menu WHERE menu_id BETWEEN 9500 AND 9551;
DELETE FROM sys_menu WHERE menu_id BETWEEN 9500 AND 9551;

DELETE FROM sys_dict_data WHERE dict_type IN ('busi_package_status', 'busi_box_status', 'busi_box_category');
DELETE FROM sys_dict_type WHERE dict_type IN ('busi_package_status', 'busi_box_status', 'busi_box_category');

DROP TABLE IF EXISTS `busi_package`;
DROP TABLE IF EXISTS `busi_box`;
