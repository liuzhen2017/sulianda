package com.ruoyi.project.warehouse.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.framework.aspectj.lang.annotation.Excel;
import com.ruoyi.framework.web.domain.BaseEntity;
import lombok.Data;

import java.util.Date;

/**
 * 包裹入库对象 busi_package
 * <p>
 * 仓库扫描国内快递单号入库，归属到指定客户，每条包裹拍照留存；
 * 多个包裹可合并到一个箱(busi_box)。
 *
 * @author ruoyi
 * @date 2026-12-01
 */
@Data
public class BusiPackage extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 国内快递单号(扫码录入) */
    @Excel(name = "快递单号", width = 28)
    private String trackingNo;

    /** 国内快递公司 */
    @Excel(name = "快递公司")
    private String expressCompany;

    /** 所属客户ID(sys_user.user_id) */
    private Long custId;

    /** 所属客户昵称(关联 sys_user.nick_name) */
    @Excel(name = "客户名称")
    private String custName;

    /** 所属客户账号(关联 sys_user.user_name) */
    @Excel(name = "客户账号")
    private String custUserName;

    /** 状态(1-已入库 2-已装箱 3-已出库) */
    @Excel(name = "状态", dictType = "busi_package_status")
    private String status;

    /** 包裹照片(逗号分隔，默认2张) */
    private String photos;

    /** 所属箱ID(busi_box.id) */
    private Long boxId;

    /** 箱号(关联 busi_box.box_no) */
    @Excel(name = "箱号", width = 22)
    private String boxNo;

    /** 国外单号(关联 busi_box.tracking_no_abroad) */
    @Excel(name = "国外单号", width = 28)
    private String trackingNoAbroad;

    /** 箱分类/线路(关联 busi_box.category) */
    @Excel(name = "箱分类/线路")
    private String boxCategory;

    /** 箱备注(关联 busi_box.remark) */
    @Excel(name = "箱备注", width = 30)
    private String boxRemark;

    /** 所在箱重量 kg(关联 busi_box.weight) */
    private java.math.BigDecimal boxWeight;

    /** 所在箱长 cm(关联 busi_box.length) */
    private java.math.BigDecimal boxLength;

    /** 所在箱宽 cm(关联 busi_box.width) */
    private java.math.BigDecimal boxWidth;

    /** 所在箱高 cm(关联 busi_box.height) */
    private java.math.BigDecimal boxHeight;

    /** 入库时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "入库时间", width = 20, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date inDate;

    /** 入库操作人 */
    @Excel(name = "入库操作人")
    private String inBy;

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
}
