package com.ruoyi.project.warehouse.service;

import java.util.List;

import com.ruoyi.project.warehouse.domain.BusiBox;

/**
 * 装箱Service接口
 *
 * @author ruoyi
 * @date 2026-12-01
 */
public interface IBusiBoxService {
    /**
     * 查询箱
     *
     * @param id 箱主键
     * @return 箱
     */
    public BusiBox selectBusiBoxById(Long id);

    /**
     * 查询箱列表
     *
     * @param busiBox 箱
     * @return 箱集合
     */
    public List<BusiBox> selectBusiBoxList(BusiBox busiBox);

    /**
     * 新增箱(箱号自动生成)
     *
     * @param busiBox 箱
     * @return 结果
     */
    public int insertBusiBox(BusiBox busiBox);

    /**
     * 修改箱(分类/线路、国外单号、备注)
     *
     * @param busiBox 箱
     * @return 结果
     */
    public int updateBusiBox(BusiBox busiBox);

    /**
     * 箱出库(箱内包裹同步置为已出库)
     *
     * @param ids 箱ID集合
     * @return 结果
     */
    public int outbound(Long[] ids);

    /**
     * 撤销出库(箱内包裹恢复为已装箱)
     *
     * @param ids 箱ID集合
     * @return 结果
     */
    public int revertOutbound(Long[] ids);

    /**
     * 批量删除箱(仅未出库的箱可删除，箱内包裹自动回到已入库)
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteBusiBoxByIds(Long[] ids);

    /**
     * 生成新箱号 BOX+yyyyMMdd+4位流水
     *
     * @return 箱号
     */
    public String generateBoxNo();
}
