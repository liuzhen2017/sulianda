package com.ruoyi.project.warehouse.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.framework.security.LoginUser;
import com.ruoyi.project.warehouse.domain.BusiBox;
import com.ruoyi.project.warehouse.domain.BusiPackage;
import com.ruoyi.project.warehouse.mapper.BusiBoxMapper;
import com.ruoyi.project.warehouse.mapper.BusiPackageMapper;
import com.ruoyi.project.warehouse.service.IBusiBoxService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/**
 * 装箱Service业务层处理
 *
 * @author ruoyi
 * @date 2026-12-01
 */
@Service
@Slf4j
public class BusiBoxServiceImpl implements IBusiBoxService {
    /** 已装箱 */
    public static final String STATUS_PACKED = "0";
    /** 已出库 */
    public static final String STATUS_OUT = "1";

    private static final String BOX_NO_PREFIX = "BOX";
    private static final int MAX_BOX_NO_RETRY = 10;

    @Autowired
    private BusiBoxMapper busiBoxMapper;

    @Autowired
    private BusiPackageMapper busiPackageMapper;

    @Override
    public BusiBox selectBusiBoxById(Long id) {
        BusiBox box = busiBoxMapper.selectBusiBoxById(id);
        if (box != null) {
            box.setPackages(busiPackageMapper.selectBusiPackageListByBoxId(id));
        }
        return box;
    }

    @Override
    public List<BusiBox> selectBusiBoxList(BusiBox busiBox) {
        return busiBoxMapper.selectBusiBoxList(busiBox);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertBusiBox(BusiBox busiBox) {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        Date now = new Date();
        if (StringUtils.isEmpty(busiBox.getBoxNo())) {
            // 并发下流水号可能撞号，利用唯一索引重试
            for (int i = 0; i < MAX_BOX_NO_RETRY; i++) {
                String boxNo = generateBoxNo();
                if (busiBoxMapper.selectBusiBoxByBoxNo(boxNo) == null) {
                    busiBox.setBoxNo(boxNo);
                    break;
                }
            }
            if (StringUtils.isEmpty(busiBox.getBoxNo())) {
                throw new ServiceException("箱号生成失败，请重试");
            }
        } else if (busiBoxMapper.selectBusiBoxByBoxNo(busiBox.getBoxNo()) != null) {
            throw new ServiceException("箱号 " + busiBox.getBoxNo() + " 已存在");
        }
        if (StringUtils.isEmpty(busiBox.getStatus())) {
            busiBox.setStatus(STATUS_PACKED);
        }
        if (busiBox.getPackDate() == null) {
            busiBox.setPackDate(now);
        }
        busiBox.setCreatedDate(now);
        busiBox.setUpdatedDate(now);
        busiBox.setCreatedBy(loginUser.getUsername());
        busiBox.setUpdatedBy(loginUser.getUsername());
        busiBox.setDeptId(loginUser.getDeptId());
        return busiBoxMapper.insertBusiBox(busiBox);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateBusiBox(BusiBox busiBox) {
        BusiBox current = busiBoxMapper.selectBusiBoxById(busiBox.getId());
        if (current == null) {
            throw new ServiceException("箱不存在");
        }
        busiBox.setUpdatedBy(SecurityUtils.getUsername());
        busiBox.setUpdatedDate(new Date());
        return busiBoxMapper.updateBusiBox(busiBox);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int outbound(Long[] ids) {
        if (ids == null || ids.length == 0) {
            throw new ServiceException("请选择要出库的箱");
        }
        String operName = SecurityUtils.getUsername();
        Date now = new Date();
        int rows = 0;
        for (Long id : ids) {
            BusiBox box = busiBoxMapper.selectBusiBoxById(id);
            if (box == null) {
                throw new ServiceException("箱不存在：" + id);
            }
            if (STATUS_OUT.equals(box.getStatus())) {
                continue;
            }
            busiPackageMapper.outboundByBoxId(id, now, operName);
            rows += busiBoxMapper.updateStatusByIds(new Long[]{id}, STATUS_OUT, now, operName);
        }
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int revertOutbound(Long[] ids) {
        if (ids == null || ids.length == 0) {
            throw new ServiceException("请选择要撤销出库的箱");
        }
        String operName = SecurityUtils.getUsername();
        Date now = new Date();
        int rows = 0;
        for (Long id : ids) {
            BusiBox box = busiBoxMapper.selectBusiBoxById(id);
            if (box == null) {
                throw new ServiceException("箱不存在：" + id);
            }
            if (!STATUS_OUT.equals(box.getStatus())) {
                continue;
            }
            busiPackageMapper.revertOutboundByBoxId(id, operName);
            rows += busiBoxMapper.updateStatusByIds(new Long[]{id}, STATUS_PACKED, now, operName);
        }
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteBusiBoxByIds(Long[] ids) {
        if (ids == null || ids.length == 0) {
            throw new ServiceException("请选择要删除的箱");
        }
        String operName = SecurityUtils.getUsername();
        int rows = 0;
        for (Long id : ids) {
            BusiBox box = busiBoxMapper.selectBusiBoxById(id);
            if (box == null) {
                continue;
            }
            if (STATUS_OUT.equals(box.getStatus())) {
                throw new ServiceException("箱 " + box.getBoxNo() + " 已出库，不能删除");
            }
            // 箱内包裹回到“已入库”
            busiPackageMapper.clearBoxByBoxId(id, operName);
            rows += busiBoxMapper.deleteBusiBoxById(id);
        }
        return rows;
    }

    @Override
    public String generateBoxNo() {
        String prefix = BOX_NO_PREFIX + DateUtils.dateTimeNow("yyyyMMdd");
        String maxBoxNo = busiBoxMapper.selectMaxBoxNoLike(prefix);
        int seq = 1;
        if (StringUtils.isNotEmpty(maxBoxNo)) {
            try {
                seq = Integer.parseInt(maxBoxNo.substring(prefix.length())) + 1;
            } catch (NumberFormatException e) {
                log.warn("箱号流水解析失败: {}", maxBoxNo);
            }
        }
        return prefix + String.format("%04d", seq);
    }
}
