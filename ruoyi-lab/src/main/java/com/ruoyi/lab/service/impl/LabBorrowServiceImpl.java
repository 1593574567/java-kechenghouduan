package com.ruoyi.lab.service.impl;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.lab.domain.LabBorrow;
import com.ruoyi.lab.domain.LabDevice;
import com.ruoyi.lab.mapper.LabBorrowMapper;
import com.ruoyi.lab.mapper.LabDeviceMapper;
import com.ruoyi.lab.service.ILabBorrowService;

/**
 * 实验室设备借用申请 服务层实现
 *
 * 业务规则：
 * 1. 只有“在库”的设备可以申请借用，同一设备同时只允许存在一条进行中的申请；
 * 2. 审批只能对“待审批”的申请操作；
 * 3. 借出只允许对“已批准”的申请操作，同时把设备状态改为“借出”；
 * 4. 归还只允许对“已借出”的申请操作，同时把设备状态改为“在库”。
 * 5. 进行中的借用申请（已批准、已借出）不能删除；待审批、已归还、已驳回、已取消可以删除。
 * 6. 修改借用设备时，新设备不能已有其他进行中的借用申请。
 *
 * @author ruoyi-langchain4j course design
 */
@Service
public class LabBorrowServiceImpl implements ILabBorrowService
{
    /** 允许删除的借用申请状态：待审批、已归还、已驳回、已取消。 */
    private static final Set<String> DELETABLE_STATUSES = Set.of("0", "3", "4", "5");

    @Autowired
    private LabBorrowMapper labBorrowMapper;

    @Autowired
    private LabDeviceMapper labDeviceMapper;

    @Override
    public LabBorrow selectLabBorrowById(Long borrowId)
    {
        return labBorrowMapper.selectLabBorrowById(borrowId);
    }

    @Override
    public List<LabBorrow> selectLabBorrowList(LabBorrow borrow)
    {
        return labBorrowMapper.selectLabBorrowList(borrow);
    }

    @Override
    public List<LabBorrow> selectOverdueBorrowList(LabBorrow borrow)
    {
        return labBorrowMapper.selectOverdueBorrowList(borrow == null ? new LabBorrow() : borrow);
    }

    @Override
    public int countOverdueBorrows(List<LabBorrow> borrows, Date now)
    {
        if (borrows == null || borrows.isEmpty())
        {
            return 0;
        }
        Date reference = now == null ? new Date() : now;
        int count = 0;
        for (LabBorrow borrow : borrows)
        {
            if (borrow != null && "2".equals(borrow.getStatus()) && borrow.getEndTime() != null
                    && borrow.getEndTime().before(reference))
            {
                count++;
            }
        }
        return count;
    }

    @Override
    public int insertLabBorrow(LabBorrow borrow)
    {
        if (borrow.getDeviceId() == null)
        {
            throw new ServiceException("请选择借用设备");
        }
        if (StringUtils.isBlank(borrow.getBorrowReason()))
        {
            throw new ServiceException("借用事由不能为空");
        }
        if (borrow.getApplicantId() == null)
        {
            throw new ServiceException("申请人不能为空");
        }
        if (borrow.getStartTime() != null && borrow.getEndTime() != null
                && borrow.getEndTime().before(borrow.getStartTime()))
        {
            throw new ServiceException("预计归还时间不能早于预计借出时间");
        }
        LabDevice device = labDeviceMapper.selectLabDeviceById(borrow.getDeviceId());
        if (device == null)
        {
            throw new ServiceException("设备不存在");
        }
        if (!"0".equals(device.getStatus()))
        {
            throw new ServiceException("设备当前不可借用（状态：" + deviceStatusText(device.getStatus()) + "）");
        }
        if (labBorrowMapper.countActiveByDeviceId(borrow.getDeviceId()) > 0)
        {
            throw new ServiceException("该设备已有进行中的借用申请，请勿重复提交");
        }
        borrow.setApplyNo(generateNo("BR"));
        borrow.setStatus("0");
        if (StringUtils.isBlank(borrow.getCreateBy()))
        {
            borrow.setCreateBy("system");
        }
        return labBorrowMapper.insertLabBorrow(borrow);
    }

    @Override
    public int updateLabBorrow(LabBorrow borrow)
    {
        LabBorrow old = requireBorrow(borrow.getBorrowId());
        if (!"0".equals(old.getStatus()))
        {
            throw new ServiceException("只有待审批的申请可以修改");
        }
        if (borrow.getDeviceId() != null && !borrow.getDeviceId().equals(old.getDeviceId()))
        {
            LabDevice device = labDeviceMapper.selectLabDeviceById(borrow.getDeviceId());
            if (device == null || !"0".equals(device.getStatus()))
            {
                throw new ServiceException("所选设备当前不可借用");
            }
            if (labBorrowMapper.countActiveByDeviceId(borrow.getDeviceId()) > 0)
            {
                throw new ServiceException("所选设备已有进行中的借用申请，请勿重复提交");
            }
        }
        if (borrow.getDeviceId() == null)
        {
            borrow.setDeviceId(old.getDeviceId());
        }
        if (borrow.getApplicantId() == null)
        {
            borrow.setApplicantId(old.getApplicantId());
        }
        if (borrow.getApplicantName() == null)
        {
            borrow.setApplicantName(old.getApplicantName());
        }
        if (StringUtils.isBlank(borrow.getBorrowReason()))
        {
            borrow.setBorrowReason(old.getBorrowReason());
        }
        borrow.setStartTime(borrow.getStartTime() == null ? old.getStartTime() : borrow.getStartTime());
        borrow.setEndTime(borrow.getEndTime() == null ? old.getEndTime() : borrow.getEndTime());
        if (borrow.getStartTime() != null && borrow.getEndTime() != null
                && borrow.getEndTime().before(borrow.getStartTime()))
        {
            throw new ServiceException("预计归还时间不能早于预计借出时间");
        }
        borrow.setStatus(old.getStatus());
        return labBorrowMapper.updateLabBorrow(borrow);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approveLabBorrow(Long borrowId, boolean approved, String approveRemark, String operator)
    {
        LabBorrow borrow = requireBorrow(borrowId);
        if (!"0".equals(borrow.getStatus()))
        {
            throw new ServiceException("当前申请状态不允许审批");
        }
        borrow.setStatus(approved ? "1" : "4");
        borrow.setApproveBy(operator);
        borrow.setApproveTime(new Date());
        borrow.setApproveRemark(approveRemark == null ? "" : approveRemark);
        borrow.setUpdateBy(operator);
        labBorrowMapper.updateLabBorrow(borrow);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void issueLabBorrow(Long borrowId, String operator)
    {
        LabBorrow borrow = requireBorrow(borrowId);
        if (!"1".equals(borrow.getStatus()))
        {
            throw new ServiceException("只有已批准的申请可以办理借出");
        }
        LabDevice device = labDeviceMapper.selectLabDeviceById(borrow.getDeviceId());
        if (device == null)
        {
            throw new ServiceException("设备不存在");
        }
        if (!"0".equals(device.getStatus()))
        {
            throw new ServiceException("设备当前不在库，无法借出");
        }
        borrow.setStatus("2");
        borrow.setUpdateBy(operator);
        labBorrowMapper.updateLabBorrow(borrow);
        labDeviceMapper.updateLabDeviceStatus(device.getDeviceId(), "1");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void returnLabBorrow(Long borrowId, String operator)
    {
        LabBorrow borrow = requireBorrow(borrowId);
        if (!"2".equals(borrow.getStatus()))
        {
            throw new ServiceException("只有已借出的申请可以归还");
        }
        borrow.setStatus("3");
        borrow.setReturnTime(new Date());
        borrow.setUpdateBy(operator);
        labBorrowMapper.updateLabBorrow(borrow);
        LabDevice device = labDeviceMapper.selectLabDeviceById(borrow.getDeviceId());
        if (device != null)
        {
            labDeviceMapper.updateLabDeviceStatus(device.getDeviceId(), "0");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelLabBorrow(Long borrowId, String operator)
    {
        LabBorrow borrow = requireBorrow(borrowId);
        if (!"0".equals(borrow.getStatus()))
        {
            throw new ServiceException("只有待审批的申请可以取消");
        }
        borrow.setStatus("5");
        borrow.setUpdateBy(operator);
        labBorrowMapper.updateLabBorrow(borrow);
    }

    @Override
    public List<Map<String, Object>> selectBorrowMonthStats()
    {
        return labBorrowMapper.selectBorrowMonthStats();
    }

    @Override
    public int deleteLabBorrowById(Long borrowId)
    {
        assertDeletable(requireBorrow(borrowId));
        return labBorrowMapper.deleteLabBorrowById(borrowId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteLabBorrowByIds(Long[] borrowIds)
    {
        if (borrowIds == null || borrowIds.length == 0)
        {
            return 0;
        }
        for (Long borrowId : borrowIds)
        {
            assertDeletable(requireBorrow(borrowId));
        }
        return labBorrowMapper.deleteLabBorrowByIds(borrowIds);
    }

    private void assertDeletable(LabBorrow borrow)
    {
        if (borrow.getStatus() == null || !DELETABLE_STATUSES.contains(borrow.getStatus()))
        {
            throw new ServiceException("进行中的借用申请不能删除（当前状态：" + borrowStatusText(borrow.getStatus())
                    + "）；只能删除待审批、已归还、已驳回或已取消的记录");
        }
    }

    private LabBorrow requireBorrow(Long borrowId)
    {
        if (borrowId == null)
        {
            throw new ServiceException("借用申请ID不能为空");
        }
        LabBorrow borrow = labBorrowMapper.selectLabBorrowById(borrowId);
        if (borrow == null)
        {
            throw new ServiceException("借用申请不存在");
        }
        return borrow;
    }

    private String generateNo(String prefix)
    {
        return prefix + new SimpleDateFormat("yyyyMMddHHmmssSSS").format(new Date())
                + ThreadLocalRandom.current().nextInt(100, 1000);
    }

    private String deviceStatusText(String status)
    {
        if ("0".equals(status))
        {
            return "在库";
        }
        if ("1".equals(status))
        {
            return "借出";
        }
        if ("2".equals(status))
        {
            return "维修中";
        }
        if ("3".equals(status))
        {
            return "报废";
        }
        return status;
    }

    private String borrowStatusText(String status)
    {
        if ("0".equals(status))
        {
            return "待审批";
        }
        if ("1".equals(status))
        {
            return "已批准";
        }
        if ("2".equals(status))
        {
            return "已借出";
        }
        if ("3".equals(status))
        {
            return "已归还";
        }
        if ("4".equals(status))
        {
            return "已驳回";
        }
        if ("5".equals(status))
        {
            return "已取消";
        }
        return StringUtils.defaultString(status, "未知");
    }
}
