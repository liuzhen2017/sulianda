package com.ruoyi.project.warehouse.controller;

import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.framework.aspectj.lang.annotation.Log;
import com.ruoyi.framework.aspectj.lang.enums.BusinessType;
import com.ruoyi.framework.web.controller.BaseController;
import com.ruoyi.framework.web.domain.AjaxResult;
import com.ruoyi.framework.web.page.TableDataInfo;
import com.ruoyi.project.warehouse.domain.BusiBox;
import com.ruoyi.project.warehouse.input.PackageBoxInput;
import com.ruoyi.project.warehouse.service.IBusiBoxService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 装箱Controller
 * <p>
 * 勾选包裹合并成箱(见 BusiPackageController#pack)，在箱上填写国外单号、备注，出库。
 *
 * @author ruoyi
 * @date 2026-12-01
 */
@RestController
@RequestMapping("/warehouse/box")
public class BusiBoxController extends BaseController {
    @Autowired
    private IBusiBoxService busiBoxService;

    /**
     * 查询箱列表
     */
    @PreAuthorize("@ss.hasPermi('warehouse:box:list')")
    @GetMapping("/list")
    public TableDataInfo list(BusiBox busiBox) {
        startPage();
        List<BusiBox> list = busiBoxService.selectBusiBoxList(busiBox);
        return getDataTable(list);
    }

    /**
     * 获取箱详细信息(含箱内包裹)
     */
    @PreAuthorize("@ss.hasPermi('warehouse:box:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(busiBoxService.selectBusiBoxById(id));
    }

    /**
     * 修改箱(箱号、分类/线路、国外单号、重量尺寸、备注)
     */
    @PreAuthorize("@ss.hasPermi('warehouse:box:edit')")
    @Log(title = "装箱", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody BusiBox busiBox) {
        return toAjax(busiBoxService.updateBusiBox(busiBox));
    }

    /**
     * 箱出库(箱内包裹同步已出库)
     */
    @PreAuthorize("@ss.hasPermi('warehouse:box:outbound')")
    @Log(title = "箱出库", businessType = BusinessType.UPDATE)
    @PutMapping("/outbound")
    public AjaxResult outbound(@RequestBody PackageBoxInput input) {
        return toAjax(busiBoxService.outbound(input.getIds()));
    }

    /**
     * 撤销出库
     */
    @PreAuthorize("@ss.hasPermi('warehouse:box:revert')")
    @Log(title = "撤销箱出库", businessType = BusinessType.UPDATE)
    @PutMapping("/revert")
    public AjaxResult revert(@RequestBody PackageBoxInput input) {
        return toAjax(busiBoxService.revertOutbound(input.getIds()));
    }

    /**
     * 导出箱列表
     */
    @PreAuthorize("@ss.hasPermi('warehouse:box:export')")
    @Log(title = "装箱", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, BusiBox busiBox) {
        List<BusiBox> list = busiBoxService.selectBusiBoxList(busiBox);
        ExcelUtil<BusiBox> util = new ExcelUtil<BusiBox>(BusiBox.class);
        util.exportExcel(response, list, "装箱数据");
    }

    /**
     * 删除箱(仅未出库，箱内包裹回到已入库)
     */
    @PreAuthorize("@ss.hasPermi('warehouse:box:remove')")
    @Log(title = "装箱", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(busiBoxService.deleteBusiBoxByIds(ids));
    }
}
