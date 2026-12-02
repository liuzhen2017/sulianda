-- 回滚：删除箱的 重量 / 尺寸 字段
ALTER TABLE `busi_box`
  DROP COLUMN `weight`,
  DROP COLUMN `length`,
  DROP COLUMN `width`,
  DROP COLUMN `height`;
