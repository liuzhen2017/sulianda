-- ------------------------------------------------------------------
-- 扫码入库 / 装箱管理 模块
-- 1. busi_package  包裹入库表（扫描国内快递单号入库，按客户归属，拍照2张）
-- 2. busi_box      装箱表（多个包裹合并成一箱，箱号自动生成，手填国外单号、备注）
-- 3. 字典、菜单、角色绑定
-- 可重复执行（CREATE TABLE IF NOT EXISTS / INSERT IGNORE）
-- ------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `busi_package` (
  `id`               bigint       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tracking_no`      varchar(64)  NOT NULL                COMMENT '国内快递单号(扫码录入)',
  `express_company`  varchar(64)  DEFAULT NULL            COMMENT '国内快递公司',
  `cust_id`          bigint       NOT NULL                COMMENT '所属客户ID(sys_user.user_id)',
  `status`           char(1)      NOT NULL DEFAULT '1'    COMMENT '状态(1-已入库 2-已装箱 3-已出库)',
  `photos`           varchar(1000) DEFAULT NULL           COMMENT '包裹照片(逗号分隔，默认2张)',
  `box_id`           bigint       DEFAULT NULL            COMMENT '所属箱ID(busi_box.id)',
  `in_date`          datetime     DEFAULT NULL            COMMENT '入库时间',
  `in_by`            varchar(64)  DEFAULT NULL            COMMENT '入库操作人',
  `out_date`         datetime     DEFAULT NULL            COMMENT '出库时间',
  `remark`           varchar(500) DEFAULT NULL            COMMENT '备注',
  `created_date`     datetime     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_date`     datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by`       varchar(64)  DEFAULT NULL            COMMENT '创建人',
  `updated_by`       varchar(64)  DEFAULT NULL            COMMENT '更新人',
  `dept_id`          bigint       DEFAULT NULL            COMMENT '部门ID',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_busi_package_tracking_no` (`tracking_no`),
  KEY `idx_busi_package_cust_id` (`cust_id`),
  KEY `idx_busi_package_box_id` (`box_id`),
  KEY `idx_busi_package_status` (`status`),
  KEY `idx_busi_package_in_date` (`in_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='包裹入库';

CREATE TABLE IF NOT EXISTS `busi_box` (
  `id`                  bigint        NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `box_no`              varchar(32)   NOT NULL                COMMENT '箱号(自动生成 BOX+yyyyMMdd+4位流水)',
  `category`            varchar(64)   DEFAULT NULL            COMMENT '分类/线路',
  `tracking_no_abroad`  varchar(64)   DEFAULT NULL            COMMENT '国外单号(手动填写)',
  `status`              char(1)       NOT NULL DEFAULT '0'    COMMENT '状态(0-已装箱 1-已出库)',
  `pack_date`           datetime      DEFAULT NULL            COMMENT '装箱时间',
  `out_date`            datetime      DEFAULT NULL            COMMENT '出库时间',
  `remark`              varchar(1000) DEFAULT NULL            COMMENT '备注(如改地址到哪里)',
  `created_date`        datetime      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_date`        datetime      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by`          varchar(64)   DEFAULT NULL            COMMENT '创建人',
  `updated_by`          varchar(64)   DEFAULT NULL            COMMENT '更新人',
  `dept_id`             bigint        DEFAULT NULL            COMMENT '部门ID',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_busi_box_no` (`box_no`),
  KEY `idx_busi_box_status` (`status`),
  KEY `idx_busi_box_created_date` (`created_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='装箱';

-- ------------------------------------------------------------------
-- 字典
-- ------------------------------------------------------------------
-- sys_dict_type 对 dict_type 有唯一索引，INSERT IGNORE 可防止重复执行
INSERT IGNORE INTO sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
VALUES ('包裹状态', 'busi_package_status', '0', 'admin', NOW(), '扫码入库包裹状态');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT * FROM (
  SELECT 1 AS dict_sort, '已入库' AS dict_label, '1' AS dict_value, 'busi_package_status' AS dict_type, '' AS css_class, 'primary' AS list_class, 'N' AS is_default, '0' AS status, 'admin' AS create_by, NOW() AS create_time, '' AS remark UNION ALL
  SELECT 2, '已装箱', '2', 'busi_package_status', '', 'warning', 'N', '0', 'admin', NOW(), '' UNION ALL
  SELECT 3, '已出库', '3', 'busi_package_status', '', 'success', 'N', '0', 'admin', NOW(), ''
) AS t
WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM sys_dict_data WHERE dict_type = 'busi_package_status') x);

INSERT IGNORE INTO sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
VALUES ('箱状态', 'busi_box_status', '0', 'admin', NOW(), '装箱状态');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT * FROM (
  SELECT 1 AS dict_sort, '已装箱' AS dict_label, '0' AS dict_value, 'busi_box_status' AS dict_type, '' AS css_class, 'warning' AS list_class, 'N' AS is_default, '0' AS status, 'admin' AS create_by, NOW() AS create_time, '' AS remark UNION ALL
  SELECT 2, '已出库', '1', 'busi_box_status', '', 'success', 'N', '0', 'admin', NOW(), ''
) AS t
WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM sys_dict_data WHERE dict_type = 'busi_box_status') x);

-- 箱分类/线路：可在“系统管理-字典管理”里增删改
INSERT IGNORE INTO sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
VALUES ('箱分类/线路', 'busi_box_category', '0', 'admin', NOW(), '装箱分类，按线路/国家，可在字典管理维护');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT * FROM (
  SELECT 1 AS dict_sort, '美国线' AS dict_label, '美国线' AS dict_value, 'busi_box_category' AS dict_type, '' AS css_class, 'default' AS list_class, 'N' AS is_default, '0' AS status, 'admin' AS create_by, NOW() AS create_time, '' AS remark UNION ALL
  SELECT 2, '加拿大线', '加拿大线', 'busi_box_category', '', 'default', 'N', '0', 'admin', NOW(), '' UNION ALL
  SELECT 3, '欧洲线', '欧洲线', 'busi_box_category', '', 'default', 'N', '0', 'admin', NOW(), '' UNION ALL
  SELECT 4, '澳洲线', '澳洲线', 'busi_box_category', '', 'default', 'N', '0', 'admin', NOW(), '' UNION ALL
  SELECT 5, '东南亚线', '东南亚线', 'busi_box_category', '', 'default', 'N', '0', 'admin', NOW(), '' UNION ALL
  SELECT 6, '日本线', '日本线', 'busi_box_category', '', 'default', 'N', '0', 'admin', NOW(), '' UNION ALL
  SELECT 7, '其他', '其他', 'busi_box_category', '', 'default', 'N', '0', 'admin', NOW(), ''
) AS t
WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM sys_dict_data WHERE dict_type = 'busi_box_category') x);

-- ------------------------------------------------------------------
-- 菜单（ID 使用 9500 段，INSERT IGNORE 防止重复执行）
-- ------------------------------------------------------------------
-- 仓库端目录：扫码仓储
INSERT IGNORE INTO sys_menu VALUES (9500, '扫码仓储', 0, 3, 'pkg', NULL, '', 1, 0, 'M', '0', '0', '', 'clipboard', 'admin', NOW(), '', NULL, '扫码入库/包裹/装箱目录');
INSERT IGNORE INTO sys_menu VALUES (9501, '扫码入库', 9500, 1, 'scan', 'warehouse/package/scan', '', 1, 1, 'C', '0', '0', 'warehouse:package:scan', 'form', 'admin', NOW(), '', NULL, '扫描快递单号入库并拍照');
INSERT IGNORE INTO sys_menu VALUES (9502, '包裹管理', 9500, 2, 'package', 'warehouse/package/index', '', 1, 0, 'C', '0', '0', 'warehouse:package:list', 'shopping', 'admin', NOW(), '', NULL, '包裹列表，勾选合并装箱');
INSERT IGNORE INTO sys_menu VALUES (9503, '装箱管理', 9500, 3, 'box', 'warehouse/box/index', '', 1, 0, 'C', '0', '0', 'warehouse:box:list', 'checkbox', 'admin', NOW(), '', NULL, '箱列表，填写国外单号/备注，出库');

INSERT IGNORE INTO sys_menu VALUES (9510, '包裹查询', 9502, 1, '', '', '', 1, 0, 'F', '0', '0', 'warehouse:package:query', '#', 'admin', NOW(), '', NULL, '');
INSERT IGNORE INTO sys_menu VALUES (9511, '包裹修改', 9502, 2, '', '', '', 1, 0, 'F', '0', '0', 'warehouse:package:edit', '#', 'admin', NOW(), '', NULL, '');
INSERT IGNORE INTO sys_menu VALUES (9512, '包裹删除', 9502, 3, '', '', '', 1, 0, 'F', '0', '0', 'warehouse:package:remove', '#', 'admin', NOW(), '', NULL, '');
INSERT IGNORE INTO sys_menu VALUES (9513, '包裹导出', 9502, 4, '', '', '', 1, 0, 'F', '0', '0', 'warehouse:package:export', '#', 'admin', NOW(), '', NULL, '');
INSERT IGNORE INTO sys_menu VALUES (9514, '合并装箱', 9502, 5, '', '', '', 1, 0, 'F', '0', '0', 'warehouse:package:pack', '#', 'admin', NOW(), '', NULL, '');
INSERT IGNORE INTO sys_menu VALUES (9515, '移出箱', 9502, 6, '', '', '', 1, 0, 'F', '0', '0', 'warehouse:package:unpack', '#', 'admin', NOW(), '', NULL, '');

INSERT IGNORE INTO sys_menu VALUES (9520, '装箱查询', 9503, 1, '', '', '', 1, 0, 'F', '0', '0', 'warehouse:box:query', '#', 'admin', NOW(), '', NULL, '');
INSERT IGNORE INTO sys_menu VALUES (9521, '装箱修改', 9503, 2, '', '', '', 1, 0, 'F', '0', '0', 'warehouse:box:edit', '#', 'admin', NOW(), '', NULL, '');
INSERT IGNORE INTO sys_menu VALUES (9522, '装箱删除', 9503, 3, '', '', '', 1, 0, 'F', '0', '0', 'warehouse:box:remove', '#', 'admin', NOW(), '', NULL, '');
INSERT IGNORE INTO sys_menu VALUES (9523, '装箱导出', 9503, 4, '', '', '', 1, 0, 'F', '0', '0', 'warehouse:box:export', '#', 'admin', NOW(), '', NULL, '');
INSERT IGNORE INTO sys_menu VALUES (9524, '箱出库', 9503, 5, '', '', '', 1, 0, 'F', '0', '0', 'warehouse:box:outbound', '#', 'admin', NOW(), '', NULL, '');
INSERT IGNORE INTO sys_menu VALUES (9525, '撤销出库', 9503, 6, '', '', '', 1, 0, 'F', '0', '0', 'warehouse:box:revert', '#', 'admin', NOW(), '', NULL, '');

-- 客户端菜单：我的包裹（顶级菜单）
INSERT IGNORE INTO sys_menu VALUES (9550, '我的包裹', 0, 4, 'mypackage', 'warehouse/package/my', '', 1, 0, 'C', '0', '0', 'order:package:list', 'list', 'admin', NOW(), '', NULL, '客户查看自己的包裹、照片、箱号、国外单号、备注');
INSERT IGNORE INTO sys_menu VALUES (9551, '我的包裹查询', 9550, 1, '', '', '', 1, 0, 'F', '0', '0', 'order:package:query', '#', 'admin', NOW(), '', NULL, '');

-- ------------------------------------------------------------------
-- 角色绑定（不自动执行，请按生产实际情况选择）
--   admin(userId=1) 拥有全部权限，无需绑定；仓库端菜单默认只给 admin。
--   客户角色只需要「我的包裹」，例如生产上的“普通角色”(role_id=2)：
--     INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (2, 9550), (2, 9551);
--   如需给仓库员工单独开账号，再在“系统管理-角色管理”里给对应角色勾选 9500~9525。
--   注意：不要把仓库端菜单绑给客户角色，否则客户能看到所有客户的包裹。
-- ------------------------------------------------------------------

-- 执行后请检查：
-- SELECT r.role_id, r.role_name, r.role_key, COUNT(*) menus FROM sys_role_menu rm JOIN sys_role r ON r.role_id = rm.role_id WHERE rm.menu_id BETWEEN 9500 AND 9551 GROUP BY r.role_id;
