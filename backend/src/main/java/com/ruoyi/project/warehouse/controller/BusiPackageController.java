package com.ruoyi.project.warehouse.controller;

import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.framework.aspectj.lang.annotation.Log;
import com.ruoyi.framework.aspectj.lang.enums.BusinessType;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.framework.web.controller.BaseController;
import com.ruoyi.framework.web.domain.AjaxResult;
import com.ruoyi.framework.web.page.TableDataInfo;
import com.ruoyi.project.warehouse.domain.BusiBox;
import com.ruoyi.project.warehouse.domain.BusiPackage;
import com.ruoyi.project.warehouse.input.PackageBoxInput;
import com.ruoyi.project.warehouse.service.IBusiPackageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 包裹入库Controller
 * <p>
 * 仓库端：扫码入库(归属到选定客户)、拍照、合并装箱
 * 客户端：/my/** 只能看自己的包裹
 *
 * @author ruoyi
 * @date 2026-12-01
 */
@RestController
@RequestMapping("/warehouse/package")
public class BusiPackageController extends BaseController {
    @Autowired
    private IBusiPackageService busiPackageService;

    /**
     * 查询包裹列表(仓库端)
     */
    @PreAuthorize("@ss.hasPermi('warehouse:package:list')")
    @GetMapping("/list")
    public TableDataInfo list(BusiPackage busiPackage) {
        startPage();
        List<BusiPackage> list = busiPackageService.selectBusiPackageList(busiPackage);
        return getDataTable(list);
    }

    /**
     * 查询自己的包裹列表(客户端，忽略前端传入的 custId)
     */
    @PreAuthorize("@ss.hasAnyPermi('order:package:list,warehouse:package:list')")
    @GetMapping("/my/list")
    public TableDataInfo myList(BusiPackage busiPackage) {
        if (!SecurityUtils.isAdmin(getUserId())) {
            busiPackage.setCustId(getUserId());
        }
        startPage();
        List<BusiPackage> list = busiPackageService.selectBusiPackageList(busiPackage);
        return getDataTable(list);
    }

    /**
     * 获取包裹详细信息(仓库端)
     */
    @PreAuthorize("@ss.hasPermi('warehouse:package:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(busiPackageService.selectBusiPackageById(id));
    }

    /**
     * 获取自己的包裹详细信息(客户端，只能看自己的)
     */
    @PreAuthorize("@ss.hasAnyPermi('order:package:query,order:package:list,warehouse:package:query')")
    @GetMapping("/my/{id}")
    public AjaxResult myGetInfo(@PathVariable Long id) {
        BusiPackage pkg = busiPackageService.selectBusiPackageById(id);
        if (pkg == null) {
            throw new ServiceException("包裹不存在");
        }
        if (!SecurityUtils.isAdmin(getUserId()) && !getUserId().equals(pkg.getCustId())) {
            throw new ServiceException("无权查看该包裹");
        }
        return success(pkg);
    }

    /**
     * 扫码入库
     */
    @PreAuthorize("@ss.hasPermi('warehouse:package:scan')")
    @Log(title = "扫码入库", businessType = BusinessType.INSERT)
    @PostMapping("/scan")
    public AjaxResult scan(@RequestBody BusiPackage busiPackage) {
        return success(busiPackageService.scanIn(busiPackage));
    }

    /**
     * 保存包裹照片
     */
    @PreAuthorize("@ss.hasPermi('warehouse:package:edit')")
    @Log(title = "包裹照片", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}/photos")
    public AjaxResult updatePhotos(@PathVariable Long id, @RequestBody BusiPackage busiPackage) {
        return toAjax(busiPackageService.updatePhotos(id, busiPackage.getPhotos()));
    }

    /**
     * 修改包裹(快递公司、备注、所属客户)
     */
    @PreAuthorize("@ss.hasPermi('warehouse:package:edit')")
    @Log(title = "包裹", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody BusiPackage busiPackage) {
        return toAjax(busiPackageService.updateBusiPackage(busiPackage));
    }

    /**
     * 勾选多个包裹合并成一箱(箱号自动生成，也可手工指定)
     */
    @PreAuthorize("@ss.hasPermi('warehouse:package:pack')")
    @Log(title = "合并装箱", businessType = BusinessType.INSERT)
    @PostMapping("/pack")
    public AjaxResult pack(@RequestBody PackageBoxInput input) {
        BusiBox box = busiPackageService.pack(input.getIds(), input.getCategory(), input.getRemark(), input.getBoxNo());
        return success(box);
    }

    /**
     * 把包裹加入已有且未出库的箱
     */
    @PreAuthorize("@ss.hasAnyPermi('warehouse:package:pack,warehouse:box:edit')")
    @Log(title = "包裹加入箱", businessType = BusinessType.UPDATE)
    @PostMapping("/addToBox")
    public AjaxResult addToBox(@RequestBody PackageBoxInput input) {
        return toAjax(busiPackageService.addToBox(input.getIds(), input.getBoxId()));
    }

    /**
     * 把包裹移出箱
     */
    @PreAuthorize("@ss.hasAnyPermi('warehouse:package:unpack,warehouse:box:edit')")
    @Log(title = "包裹移出箱", businessType = BusinessType.UPDATE)
    @PostMapping("/removeFromBox")
    public AjaxResult removeFromBox(@RequestBody PackageBoxInput input) {
        return toAjax(busiPackageService.removeFromBox(input.getIds()));
    }

    /**
     * 可选客户列表(扫码入库选择客户用)
     */
    @PreAuthorize("@ss.hasAnyPermi('warehouse:package:scan,warehouse:package:edit,warehouse:package:list')")
    @GetMapping("/customerOptions")
    public AjaxResult customerOptions() {
        return success(busiPackageService.selectCustomerOptions());
    }

    /**
     * 导出包裹列表
     */
    @PreAuthorize("@ss.hasPermi('warehouse:package:export')")
    @Log(title = "包裹", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, BusiPackage busiPackage) {
        List<BusiPackage> list = busiPackageService.selectBusiPackageList(busiPackage);
        ExcelUtil<BusiPackage> util = new ExcelUtil<BusiPackage>(BusiPackage.class);
        util.exportExcel(response, list, "包裹数据");
    }

    /**
     * 删除包裹(仅已入库未装箱)
     */
    @PreAuthorize("@ss.hasPermi('warehouse:package:remove')")
    @Log(title = "包裹", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(busiPackageService.deleteBusiPackageByIds(ids));
    }
}
