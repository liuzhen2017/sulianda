package com.ruoyi.project.warehouse.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.framework.security.LoginUser;
import com.ruoyi.project.system.domain.SysUser;
import com.ruoyi.project.system.mapper.SysUserMapper;
import com.ruoyi.project.warehouse.domain.BusiBox;
import com.ruoyi.project.warehouse.domain.BusiPackage;
import com.ruoyi.project.warehouse.mapper.BusiBoxMapper;
import com.ruoyi.project.warehouse.mapper.BusiPackageMapper;
import com.ruoyi.project.warehouse.output.PackageScanResult;
import com.ruoyi.project.warehouse.service.IBusiBoxService;
import com.ruoyi.project.warehouse.service.IBusiPackageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 包裹入库Service业务层处理
 *
 * @author ruoyi
 * @date 2026-12-01
 */
@Service
@Slf4j
public class BusiPackageServiceImpl implements IBusiPackageService {
    /** 已入库 */
    public static final String STATUS_IN = "1";
    /** 已装箱 */
    public static final String STATUS_BOXED = "2";
    /** 已出库 */
    public static final String STATUS_OUT = "3";

    /** 单个包裹最多照片数 */
    private static final int MAX_PHOTOS = 10;
    private static final String PHOTO_PATH_PREFIX = "/profile/upload/";

    @Autowired
    private BusiPackageMapper busiPackageMapper;

    @Autowired
    private BusiBoxMapper busiBoxMapper;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private IBusiBoxService busiBoxService;

    @Override
    public BusiPackage selectBusiPackageById(Long id) {
        return busiPackageMapper.selectBusiPackageById(id);
    }

    @Override
    public List<BusiPackage> selectBusiPackageList(BusiPackage busiPackage) {
        return busiPackageMapper.selectBusiPackageList(busiPackage);
    }

    @Override
    public PackageScanResult scanIn(BusiPackage busiPackage) {
        String trackingNo = normalizeTrackingNo(busiPackage.getTrackingNo());
        if (StringUtils.isEmpty(trackingNo)) {
            throw new ServiceException("快递单号不能为空");
        }
        // 国内快递单号最短也有10位左右，太短的基本是误输入
        if (trackingNo.length() < 8 || trackingNo.length() > 64) {
            throw new ServiceException("快递单号 " + trackingNo + " 格式不正确，请检查后重新扫描");
        }

        BusiPackage existing = busiPackageMapper.selectBusiPackageByTrackingNo(trackingNo);
        if (existing != null) {
            return PackageScanResult.of(true, existing);
        }

        Long custId = busiPackage.getCustId();
        if (custId == null) {
            throw new ServiceException("请先选择客户");
        }
        SysUser cust = sysUserMapper.selectUserById(custId);
        if (cust == null) {
            throw new ServiceException("客户不存在");
        }

        LoginUser loginUser = SecurityUtils.getLoginUser();
        Date now = new Date();
        BusiPackage pkg = new BusiPackage();
        pkg.setTrackingNo(trackingNo);
        pkg.setCustId(custId);
        pkg.setExpressCompany(StringUtils.defaultIfEmpty(busiPackage.getExpressCompany(), detectExpressCompany(trackingNo)));
        pkg.setStatus(STATUS_IN);
        pkg.setInDate(now);
        pkg.setInBy(loginUser.getUsername());
        pkg.setCreatedDate(now);
        pkg.setUpdatedDate(now);
        pkg.setCreatedBy(loginUser.getUsername());
        pkg.setUpdatedBy(loginUser.getUsername());
        pkg.setDeptId(loginUser.getDeptId());
        try {
            busiPackageMapper.insertBusiPackage(pkg);
        } catch (DuplicateKeyException e) {
            // 两台设备同时扫了同一个单号：按重复处理
            return PackageScanResult.of(true, busiPackageMapper.selectBusiPackageByTrackingNo(trackingNo));
        }
        return PackageScanResult.of(false, busiPackageMapper.selectBusiPackageById(pkg.getId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updatePhotos(Long id, String photos) {
        BusiPackage current = mustExist(id);
        current.setPhotos(String.join(",", normalizePhotos(photos)));
        current.setUpdatedBy(SecurityUtils.getUsername());
        current.setUpdatedDate(new Date());
        return busiPackageMapper.updateBusiPackage(current);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateBusiPackage(BusiPackage busiPackage) {
        BusiPackage current = mustExist(busiPackage.getId());
        if (busiPackage.getCustId() != null && !busiPackage.getCustId().equals(current.getCustId())) {
            if (STATUS_OUT.equals(current.getStatus())) {
                throw new ServiceException("包裹 " + current.getTrackingNo() + " 已出库，不能更换客户");
            }
            if (sysUserMapper.selectUserById(busiPackage.getCustId()) == null) {
                throw new ServiceException("客户不存在");
            }
            current.setCustId(busiPackage.getCustId());
        }
        if (busiPackage.getExpressCompany() != null) {
            current.setExpressCompany(busiPackage.getExpressCompany());
        }
        if (busiPackage.getRemark() != null) {
            current.setRemark(busiPackage.getRemark());
        }
        current.setUpdatedBy(SecurityUtils.getUsername());
        current.setUpdatedDate(new Date());
        return busiPackageMapper.updateBusiPackage(current);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteBusiPackageByIds(Long[] ids) {
        if (ids == null || ids.length == 0) {
            return 0;
        }
        int rows = 0;
        for (Long id : ids) {
            BusiPackage pkg = busiPackageMapper.selectBusiPackageById(id);
            if (pkg == null) {
                continue;
            }
            if (!STATUS_IN.equals(pkg.getStatus())) {
                throw new ServiceException("包裹 " + pkg.getTrackingNo() + " 已装箱/已出库，请先移出箱");
            }
            rows += busiPackageMapper.deleteBusiPackageById(id);
        }
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BusiBox pack(Long[] ids, String category, String remark, String boxNo) {
        Long[] packageIds = distinct(ids);
        if (packageIds.length == 0) {
            throw new ServiceException("请选择要装箱的包裹");
        }
        List<BusiPackage> list = busiPackageMapper.selectBusiPackageByIds(packageIds);
        if (list.size() != packageIds.length) {
            throw new ServiceException("部分包裹不存在，请刷新后重试");
        }
        for (BusiPackage pkg : list) {
            if (!STATUS_IN.equals(pkg.getStatus())) {
                throw new ServiceException("包裹 " + pkg.getTrackingNo() + " 已装箱/已出库，不能重复装箱");
            }
        }

        BusiBox box = new BusiBox();
        box.setBoxNo(StringUtils.trim(boxNo));
        box.setCategory(StringUtils.trim(category));
        box.setRemark(remark);
        busiBoxService.insertBusiBox(box);
        busiPackageMapper.updateBoxByIds(packageIds, box.getId(), STATUS_BOXED, null, SecurityUtils.getUsername());
        return busiBoxService.selectBusiBoxById(box.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int addToBox(Long[] ids, Long boxId) {
        Long[] packageIds = distinct(ids);
        BusiBox box = busiBoxMapper.selectBusiBoxById(boxId);
        if (box == null) {
            throw new ServiceException("箱不存在");
        }
        if (BusiBoxServiceImpl.STATUS_OUT.equals(box.getStatus())) {
            throw new ServiceException("箱 " + box.getBoxNo() + " 已出库，不能再添加包裹");
        }
        if (packageIds.length == 0) {
            return 0;
        }
        List<BusiPackage> list = busiPackageMapper.selectBusiPackageByIds(packageIds);
        if (list.size() != packageIds.length) {
            throw new ServiceException("部分包裹不存在，请刷新后重试");
        }
        for (BusiPackage pkg : list) {
            if (!STATUS_IN.equals(pkg.getStatus())) {
                throw new ServiceException("包裹 " + pkg.getTrackingNo() + " 已装箱/已出库，不能加入该箱");
            }
        }
        return busiPackageMapper.updateBoxByIds(packageIds, boxId, STATUS_BOXED, null, SecurityUtils.getUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int removeFromBox(Long[] ids) {
        Long[] packageIds = distinct(ids);
        if (packageIds.length == 0) {
            return 0;
        }
        List<BusiPackage> list = busiPackageMapper.selectBusiPackageByIds(packageIds);
        if (list.size() != packageIds.length) {
            throw new ServiceException("部分包裹不存在，请刷新后重试");
        }
        Set<Long> boxIds = new HashSet<>();
        for (BusiPackage pkg : list) {
            if (!STATUS_BOXED.equals(pkg.getStatus()) || pkg.getBoxId() == null) {
                throw new ServiceException("包裹 " + pkg.getTrackingNo() + " 不在箱内");
            }
            boxIds.add(pkg.getBoxId());
        }
        String operName = SecurityUtils.getUsername();
        for (Long boxId : boxIds) {
            BusiBox box = busiBoxMapper.selectBusiBoxById(boxId);
            if (box != null && BusiBoxServiceImpl.STATUS_OUT.equals(box.getStatus())) {
                throw new ServiceException("箱 " + box.getBoxNo() + " 已出库，不能移出包裹");
            }
        }
        int rows = busiPackageMapper.clearBoxByIds(packageIds, operName);
        // 箱内没有包裹了就删掉空箱
        for (Long boxId : boxIds) {
            if (busiPackageMapper.countBusiPackageByBoxId(boxId) == 0) {
                busiBoxMapper.deleteBusiBoxById(boxId);
            }
        }
        return rows;
    }

    @Override
    public List<SysUser> selectCustomerOptions() {
        return busiPackageMapper.selectCustomerOptions();
    }

    private BusiPackage mustExist(Long id) {
        BusiPackage pkg = busiPackageMapper.selectBusiPackageById(id);
        if (pkg == null) {
            throw new ServiceException("包裹不存在");
        }
        return pkg;
    }

    private static Long[] distinct(Long[] ids) {
        if (ids == null || ids.length == 0) {
            return new Long[0];
        }
        return Arrays.stream(ids).filter(id -> id != null).distinct().toArray(Long[]::new);
    }

    /** 去掉首尾及中间的空白字符 */
    private static String normalizeTrackingNo(String trackingNo) {
        if (trackingNo == null) {
            return "";
        }
        return trackingNo.replaceAll("\\s+", "");
    }

    /** 校验并整理照片地址列表，只接受本系统上传目录下的相对路径 */
    private static List<String> normalizePhotos(String photos) {
        List<String> list = new ArrayList<>();
        if (StringUtils.isEmpty(photos)) {
            return list;
        }
        for (String item : photos.split(",")) {
            String path = item.trim();
            if (StringUtils.isEmpty(path)) {
                continue;
            }
            if (!path.startsWith(PHOTO_PATH_PREFIX)) {
                throw new ServiceException("照片地址不合法：" + path);
            }
            if (!list.contains(path)) {
                list.add(path);
            }
        }
        if (list.size() > MAX_PHOTOS) {
            throw new ServiceException("单个包裹最多上传 " + MAX_PHOTOS + " 张照片");
        }
        return list;
    }

    /**
     * 根据单号规则识别国内快递公司（只识别前缀特征明确的，识别不到返回null由人工选择）
     */
    static String detectExpressCompany(String trackingNo) {
        String no = trackingNo.toUpperCase();
        if (no.startsWith("SF")) {
            return "顺丰";
        }
        if (no.startsWith("JD")) {
            return "京东";
        }
        if (no.startsWith("YT")) {
            return "圆通";
        }
        if (no.startsWith("JT")) {
            return "极兔";
        }
        if (no.matches("^E[A-Z]\\d{9}CN$")) {
            return "EMS";
        }
        if (no.matches("^[A-Z]{2}\\d{9}CN$")) {
            return "邮政";
        }
        return null;
    }
}
