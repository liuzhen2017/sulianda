package com.ruoyi.project.warehouse.mapper;

import com.ruoyi.project.system.domain.SysUser;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

import com.ruoyi.project.warehouse.domain.BusiPackage;

/**
 * 包裹入库Mapper接口
 *
 * @author ruoyi
 * @date 2026-12-01
 */
public interface BusiPackageMapper {
    /**
     * 查询包裹
     *
     * @param id 包裹主键
     * @return 包裹
     */
    public BusiPackage selectBusiPackageById(Long id);

    /**
     * 批量查询包裹
     *
     * @param ids 包裹主键集合
     * @return 包裹集合
     */
    public List<BusiPackage> selectBusiPackageByIds(Long[] ids);

    /**
     * 根据快递单号查询包裹
     *
     * @param trackingNo 国内快递单号
     * @return 包裹
     */
    public BusiPackage selectBusiPackageByTrackingNo(String trackingNo);

    /**
     * 查询包裹列表
     *
     * @param busiPackage 包裹查询条件
     * @return 包裹集合
     */
    public List<BusiPackage> selectBusiPackageList(BusiPackage busiPackage);

    /**
     * 查询指定箱内的包裹
     *
     * @param boxId 箱ID
     * @return 包裹集合
     */
    public List<BusiPackage> selectBusiPackageListByBoxId(Long boxId);

    /**
     * 统计箱内包裹数量
     *
     * @param boxId 箱ID
     * @return 包裹数量
     */
    public int countBusiPackageByBoxId(Long boxId);

    /**
     * 查询可选客户(状态正常的非管理员账号)
     *
     * @return 客户列表
     */
    public List<SysUser> selectCustomerOptions();

    /**
     * 新增包裹
     *
     * @param busiPackage 包裹
     * @return 结果
     */
    public int insertBusiPackage(BusiPackage busiPackage);

    /**
     * 修改包裹
     *
     * @param busiPackage 包裹
     * @return 结果
     */
    public int updateBusiPackage(BusiPackage busiPackage);

    /**
     * 批量把包裹放入指定箱并更新状态
     *
     * @param ids      包裹ID集合
     * @param boxId    箱ID
     * @param status   目标状态
     * @param outDate  出库时间(可为空)
     * @param operName 操作人
     * @return 结果
     */
    public int updateBoxByIds(@Param("ids") Long[] ids, @Param("boxId") Long boxId, @Param("status") String status,
                              @Param("outDate") Date outDate, @Param("operName") String operName);

    /**
     * 批量把包裹移出箱(清空箱ID并回到已入库状态)
     *
     * @param ids      包裹ID集合
     * @param operName 操作人
     * @return 结果
     */
    public int clearBoxByIds(@Param("ids") Long[] ids, @Param("operName") String operName);

    /**
     * 把箱内所有包裹移出箱(删除箱时使用)
     *
     * @param boxId    箱ID
     * @param operName 操作人
     * @return 结果
     */
    public int clearBoxByBoxId(@Param("boxId") Long boxId, @Param("operName") String operName);

    /**
     * 把箱内所有包裹标记为已出库
     *
     * @param boxId    箱ID
     * @param outDate  出库时间
     * @param operName 操作人
     * @return 结果
     */
    public int outboundByBoxId(@Param("boxId") Long boxId, @Param("outDate") Date outDate, @Param("operName") String operName);

    /**
     * 把箱内所有已出库包裹恢复为已装箱
     *
     * @param boxId    箱ID
     * @param operName 操作人
     * @return 结果
     */
    public int revertOutboundByBoxId(@Param("boxId") Long boxId, @Param("operName") String operName);

    /**
     * 删除包裹
     *
     * @param id 包裹主键
     * @return 结果
     */
    public int deleteBusiPackageById(Long id);

    /**
     * 批量删除包裹
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteBusiPackageByIds(Long[] ids);
}
