package com.ruoyi.project.warehouse.mapper;

import org.apache.ibatis.annotations.Param;

import java.util.List;

import com.ruoyi.project.warehouse.domain.BusiBox;

/**
 * 装箱Mapper接口
 *
 * @author ruoyi
 * @date 2026-12-01
 */
public interface BusiBoxMapper {
    /**
     * 查询箱
     *
     * @param id 箱主键
     * @return 箱
     */
    public BusiBox selectBusiBoxById(Long id);

    /**
     * 根据箱号查询箱
     *
     * @param boxNo 箱号
     * @return 箱
     */
    public BusiBox selectBusiBoxByBoxNo(String boxNo);

    /**
     * 查询指定前缀下的最大流水号(用于生成箱号；只统计纯数字后缀)
     *
     * @param prefix 箱号前缀，如 BOX20261201
     * @return 最大流水号数字(如 12)，不存在时返回null
     */
    public String selectMaxBoxNoLike(@Param("prefix") String prefix);

    /**
     * 查询箱列表
     *
     * @param busiBox 箱查询条件
     * @return 箱集合
     */
    public List<BusiBox> selectBusiBoxList(BusiBox busiBox);

    /**
     * 新增箱
     *
     * @param busiBox 箱
     * @return 结果
     */
    public int insertBusiBox(BusiBox busiBox);

    /**
     * 修改箱
     *
     * @param busiBox 箱
     * @return 结果
     */
    public int updateBusiBox(BusiBox busiBox);

    /**
     * 批量更新箱状态
     *
     * @param ids      箱ID集合
     * @param status   目标状态
     * @param operTime 操作时间
     * @param operName 操作人
     * @return 结果
     */
    public int updateStatusByIds(@Param("ids") Long[] ids, @Param("status") String status,
                                 @Param("operTime") java.util.Date operTime, @Param("operName") String operName);

    /**
     * 删除箱
     *
     * @param id 箱主键
     * @return 结果
     */
    public int deleteBusiBoxById(Long id);

    /**
     * 批量删除箱
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteBusiBoxByIds(Long[] ids);
}
