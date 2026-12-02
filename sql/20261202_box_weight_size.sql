-- ------------------------------------------------------------------
-- 装箱管理：箱新增 重量 / 尺寸（客户端可查看每箱的重量尺寸）
-- 可重复执行（列已存在时跳过）
-- ------------------------------------------------------------------

SET @db = DATABASE();

SET @sql = (SELECT IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'busi_box' AND COLUMN_NAME = 'weight') = 0,
  'ALTER TABLE `busi_box` ADD COLUMN `weight` decimal(10,3) DEFAULT NULL COMMENT ''重量(kg)'' AFTER `tracking_no_abroad`', 'SELECT 1'));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'busi_box' AND COLUMN_NAME = 'length') = 0,
  'ALTER TABLE `busi_box` ADD COLUMN `length` decimal(10,1) DEFAULT NULL COMMENT ''长(cm)'' AFTER `weight`', 'SELECT 1'));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'busi_box' AND COLUMN_NAME = 'width') = 0,
  'ALTER TABLE `busi_box` ADD COLUMN `width` decimal(10,1) DEFAULT NULL COMMENT ''宽(cm)'' AFTER `length`', 'SELECT 1'));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'busi_box' AND COLUMN_NAME = 'height') = 0,
  'ALTER TABLE `busi_box` ADD COLUMN `height` decimal(10,1) DEFAULT NULL COMMENT ''高(cm)'' AFTER `width`', 'SELECT 1'));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
