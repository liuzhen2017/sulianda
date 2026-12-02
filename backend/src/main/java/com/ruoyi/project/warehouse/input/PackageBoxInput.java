package com.ruoyi.project.warehouse.input;

import lombok.Data;

/**
 * 包裹/箱 批量操作入参
 *
 * @author ruoyi
 * @date 2026-12-01
 */
@Data
public class PackageBoxInput {
    /** 包裹ID集合或箱ID集合 */
    private Long[] ids;

    /** 箱ID(加入已有箱时使用) */
    private Long boxId;

    /** 分类/线路 */
    private String category;

    /** 手工指定的箱号(装箱时可选，为空则自动生成) */
    private String boxNo;

    /** 备注 */
    private String remark;
}
