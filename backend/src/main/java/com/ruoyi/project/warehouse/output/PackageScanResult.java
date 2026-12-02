package com.ruoyi.project.warehouse.output;

import com.ruoyi.project.warehouse.domain.BusiPackage;
import lombok.Data;

/**
 * 扫码入库结果
 *
 * @author ruoyi
 * @date 2026-12-01
 */
@Data
public class PackageScanResult {
    /** 是否重复扫码(单号已存在，未再次入库) */
    private boolean duplicate;

    /** 包裹信息(新建的或已存在的) */
    private BusiPackage pkg;

    public static PackageScanResult of(boolean duplicate, BusiPackage pkg) {
        PackageScanResult r = new PackageScanResult();
        r.setDuplicate(duplicate);
        r.setPkg(pkg);
        return r;
    }
}
