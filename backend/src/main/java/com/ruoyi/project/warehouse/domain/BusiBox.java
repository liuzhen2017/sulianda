package com.ruoyi.project.warehouse.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.framework.aspectj.lang.annotation.Excel;
import com.ruoyi.framework.web.domain.BaseEntity;
import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 装箱对象 busi_box
 * <p>
 * 多个已入库的包裹合并成一箱，箱号自动生成(也可手工指定，未出库前可修改)；出库时手动填写国外单号和备注。
 *
 * @author ruoyi
 * @date 2026-12-01
 */
@Data
public class BusiBox extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 箱号(自动生成 BOX+yyyyMMdd+4位流水；装箱时可手工指定，未出库前可修改) */
    @Excel(name = "箱号", width = 22)
    private String boxNo;

    /** 分类/线路 */
    @Excel(name = "分类/线路")
    private String category;

    /** 国外单号(手动填写) */
    @Excel(name = "国外单号", width = 28)
    private String trackingNoAbroad;

    /** 重量(kg) */
    @Excel(name = "重量(kg)")
    private java.math.BigDecimal weight;

    /** 长(cm) */
    @Excel(name = "长(cm)")
    private java.math.BigDecimal length;

    /** 宽(cm) */
    @Excel(name = "宽(cm)")
    private java.math.BigDecimal width;

    /** 高(cm) */
    @Excel(name = "高(cm)")
    private java.math.BigDecimal height;

    /** 状态(0-已装箱 1-已出库) */
    @Excel(name = "状态", dictType = "busi_box_status")
    private String status;

    /** 包裹数(查询统计) */
    @Excel(name = "包裹数")
    private Integer packageCount;

    /** 箱内客户名称汇总(查询统计，顿号分隔) */
    @Excel(name = "客户", width = 30)
    private String custNames;

    /** 装箱时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "装箱时间", width = 20, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date packDate;

    /** 出库时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "出库时间", width = 20, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date outDate;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createdDate;

    /** 修改时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updatedDate;

    /** 创建人 */
    private String createdBy;

    /** 修改人 */
    private String updatedBy;

    /** 部门ID */
    private Long deptId;

    /** 箱内包裹列表(详情接口返回) */
    private List<BusiPackage> packages;
}
