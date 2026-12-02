package com.ruoyi.project.warehouse.service;

import java.util.List;

import com.ruoyi.project.system.domain.SysUser;
import com.ruoyi.project.warehouse.domain.BusiBox;
import com.ruoyi.project.warehouse.domain.BusiPackage;
import com.ruoyi.project.warehouse.output.PackageScanResult;

/**
 * 包裹入库Service接口
 *
 * @author ruoyi
 * @date 2026-12-01
 */
public interface IBusiPackageService {
    /**
     * 查询包裹
     *
     * @param id 包裹主键
     * @return 包裹
     */
    public BusiPackage selectBusiPackageById(Long id);

    /**
     * 查询包裹列表
     *
     * @param busiPackage 包裹
     * @return 包裹集合
     */
    public List<BusiPackage> selectBusiPackageList(BusiPackage busiPackage);

    /**
     * 扫码入库：根据单号新增包裹并归属到指定客户；单号已存在时不重复入库
     *
     * @param busiPackage 包裹(trackingNo 必填，custId 必填)
     * @return 扫码结果(含是否重复)
     */
    public PackageScanResult scanIn(BusiPackage busiPackage);

    /**
     * 保存包裹照片
     *
     * @param id     包裹ID
     * @param photos 照片地址(逗号分隔)
     * @return 结果
     */
    public int updatePhotos(Long id, String photos);

    /**
     * 修改包裹(快递公司、备注、所属客户)
     *
     * @param busiPackage 包裹
     * @return 结果
     */
    public int updateBusiPackage(BusiPackage busiPackage);

    /**
     * 批量删除包裹(仅已入库未装箱的包裹可删除)
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteBusiPackageByIds(Long[] ids);

    /**
     * 把多个已入库的包裹合并成一箱
     *
     * @param ids     包裹ID集合
     * @param category 分类/线路(可空)
     * @param remark  备注(可空)
     * @param boxNo   手工指定的箱号(可空，为空则自动生成)
     * @return 新建的箱
     */
    public BusiBox pack(Long[] ids, String category, String remark, String boxNo);

    /**
     * 把包裹加入已有且未出库的箱
     *
     * @param ids   包裹ID集合
     * @param boxId 箱ID
     * @return 结果
     */
    public int addToBox(Long[] ids, Long boxId);

    /**
     * 把包裹移出箱(箱需未出库)
     *
     * @param ids 包裹ID集合
     * @return 结果
     */
    public int removeFromBox(Long[] ids);

    /**
     * 查询可选客户
     *
     * @return 客户列表
     */
    public List<SysUser> selectCustomerOptions();
}
