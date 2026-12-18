package com.ruoyi.lab.service.impl;

import java.text.SimpleDateFormat;
import java.util.Arrays;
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
import com.ruoyi.lab.domain.LabDevice;
import com.ruoyi.lab.domain.LabRepair;
import com.ruoyi.lab.mapper.LabDeviceMapper;
import com.ruoyi.lab.mapper.LabRepairMapper;
import com.ruoyi.lab.service.ILabRepairService;

/**
 * 实验室设备维修工单 服务层实现
 *
 * 业务规则：
 * 1. 只有“在库”的设备可以报修；报修后设备保持“在库”，派单时变为“维修中”；
 * 2. 待派单 -> 维修中 -> 待验收 -> 已完成；验收不通过时退回“维修中”；
 * 3. 验收通过后设备恢复为“在库”。
 * 4. 进行中的维修工单（维修中、待验收）不能删除；待派单、已完成、已取消可以删除。
 *
 * @author ruoyi-langchain4j course design
 */
@Service
public class LabRepairServiceImpl implements ILabRepairService
{
    private static final List<String> FAULT_LEVELS = Arrays.asList("1", "2", "3");

    /** 允许删除的维修工单状态：待派单、已完成、已取消。 */
    private static final Set<String> DELETABLE_STATUSES = Set.of("0", "3", "4");

    @Autowired
    private LabRepairMapper labRepairMapper;

    @Autowired
    private LabDeviceMapper labDeviceMapper;

    @Override
    public LabRepair selectLabRepairById(Long repairId)
    {
        return labRepairMapper.selectLabRepairById(repairId);
    }

    @Override
    public List<LabRepair> selectLabRepairList(LabRepair repair)
    {
        return labRepairMapper.selectLabRepairList(repair);
    }

    @Override
    public int insertLabRepair(LabRepair repair)
    {
        if (repair.getDeviceId() == null)
        {
            throw new ServiceException("请选择报修设备");
        }
        if (StringUtils.isBlank(repair.getFaultDesc()))
        {
            throw new ServiceException("故障描述不能为空");
        }
        LabDevice device = labDeviceMapper.selectLabDeviceById(repair.getDeviceId());
        if (device == null)
        {
            throw new ServiceException("设备不存在");
        }
        if (!"0".equals(device.getStatus()))
        {
            throw new ServiceException("只有库存中的设备可以报修");
        }
        // 同一设备同一时间只允许存在一条进行中的维修工单（与知识库中的报修制度保持一致）
        LabRepair activeQuery = new LabRepair();
        activeQuery.setDeviceId(repair.getDeviceId());
        List<LabRepair> existingRepairs = labRepairMapper.selectLabRepairList(activeQuery);
        for (LabRepair existingRepair : existingRepairs)
        {
            if ("0".equals(existingRepair.getStatus()) || "1".equals(existingRepair.getStatus())
                    || "2".equals(existingRepair.getStatus()))
            {
                throw new ServiceException("该设备已有进行中的维修工单，请勿重复报修");
            }
        }
        if (StringUtils.isBlank(repair.getFaultLevel()))
        {
            repair.setFaultLevel("1");
        }
        if (!FAULT_LEVELS.contains(repair.getFaultLevel()))
        {
            throw new ServiceException("非法的故障等级");
        }
        repair.setRepairNo(generateNo("RP"));
        repair.setStatus("0");
        repair.setAssignee("");
        if (StringUtils.isBlank(repair.getReporterName()))
        {
            repair.setReporterName("");
        }
        if (StringUtils.isBlank(repair.getCreateBy()))
        {
            repair.setCreateBy("system");
        }
        return labRepairMapper.insertLabRepair(repair);
    }

    @Override
    public int updateLabRepair(LabRepair repair)
    {
        LabRepair old = requireRepair(repair.getRepairId());
        if (!"0".equals(old.getStatus()))
        {
            throw new ServiceException("只有待派单的工单可以修改");
        }
        if (repair.getDeviceId() != null && !repair.getDeviceId().equals(old.getDeviceId()))
        {
            LabDevice device = labDeviceMapper.selectLabDeviceById(repair.getDeviceId());
            if (device == null || !"0".equals(device.getStatus()))
            {
                throw new ServiceException("所选设备当前不可报修");
            }
        }
        if (repair.getDeviceId() == null)
        {
            repair.setDeviceId(old.getDeviceId());
        }
        if (StringUtils.isBlank(repair.getFaultDesc()))
        {
            repair.setFaultDesc(old.getFaultDesc());
        }
        if (StringUtils.isBlank(repair.getFaultLevel()))
        {
            repair.setFaultLevel(old.getFaultLevel());
        }
        if (!FAULT_LEVELS.contains(repair.getFaultLevel()))
        {
            throw new ServiceException("非法的故障等级");
        }
        if (repair.getReporterId() == null)
        {
            repair.setReporterId(old.getReporterId());
        }
        if (repair.getReporterName() == null)
        {
            repair.setReporterName(old.getReporterName());
        }
        repair.setStatus(old.getStatus());
        return labRepairMapper.updateLabRepair(repair);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignLabRepair(Long repairId, String assignee, String operator)
    {
        if (StringUtils.isBlank(assignee))
        {
            throw new ServiceException("请填写维修人账号");
        }
        LabRepair repair = requireRepair(repairId);
        if (!"0".equals(repair.getStatus()))
        {
            throw new ServiceException("只有待派单的工单可以派单");
        }
        LabDevice device = labDeviceMapper.selectLabDeviceById(repair.getDeviceId());
        if (device == null)
        {
            throw new ServiceException("设备不存在");
        }
        if (!"0".equals(device.getStatus()))
        {
            throw new ServiceException("设备当前不在库，无法派单");
        }
        repair.setAssignee(assignee.trim());
        repair.setAssignTime(new Date());
        repair.setStatus("1");
        repair.setUpdateBy(operator);
        labRepairMapper.updateLabRepair(repair);
        labDeviceMapper.updateLabDeviceStatus(device.getDeviceId(), "2");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void finishLabRepair(Long repairId, String repairResult, String operator)
    {
        if (StringUtils.isBlank(repairResult))
        {
            throw new ServiceException("请填写维修结果");
        }
        LabRepair repair = requireRepair(repairId);
        if (!"1".equals(repair.getStatus()))
        {
            throw new ServiceException("只有维修中的工单可以提交维修结果");
        }
        repair.setRepairResult(repairResult);
        repair.setFinishTime(new Date());
        repair.setStatus("2");
        repair.setUpdateBy(operator);
        labRepairMapper.updateLabRepair(repair);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void acceptLabRepair(Long repairId, boolean accepted, String acceptRemark, String operator)
    {
        LabRepair repair = requireRepair(repairId);
        if (!"2".equals(repair.getStatus()))
        {
            throw new ServiceException("只有待验收的工单可以验收");
        }
        repair.setAcceptTime(new Date());
        repair.setAcceptRemark(acceptRemark == null ? "" : acceptRemark);
        repair.setUpdateBy(operator);
        if (accepted)
        {
            repair.setStatus("3");
            labRepairMapper.updateLabRepair(repair);
            LabDevice device = labDeviceMapper.selectLabDeviceById(repair.getDeviceId());
            if (device != null)
            {
                labDeviceMapper.updateLabDeviceStatus(device.getDeviceId(), "0");
            }
        }
        else
        {
            // 验收不通过：退回维修中，设备保持“维修中”
            repair.setStatus("1");
            labRepairMapper.updateLabRepair(repair);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelLabRepair(Long repairId, String operator)
    {
        LabRepair repair = requireRepair(repairId);
        if (!"0".equals(repair.getStatus()))
        {
            throw new ServiceException("只有待派单的工单可以取消");
        }
        repair.setStatus("4");
        repair.setUpdateBy(operator);
        labRepairMapper.updateLabRepair(repair);
    }

    @Override
    public List<Map<String, Object>> selectRepairMonthStats()
    {
        return labRepairMapper.selectRepairMonthStats();
    }

    @Override
    public int deleteLabRepairById(Long repairId)
    {
        assertDeletable(requireRepair(repairId));
        return labRepairMapper.deleteLabRepairById(repairId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteLabRepairByIds(Long[] repairIds)
    {
        if (repairIds == null || repairIds.length == 0)
        {
            return 0;
        }
        for (Long repairId : repairIds)
        {
            assertDeletable(requireRepair(repairId));
        }
        return labRepairMapper.deleteLabRepairByIds(repairIds);
    }

    private void assertDeletable(LabRepair repair)
    {
        if (repair.getStatus() == null || !DELETABLE_STATUSES.contains(repair.getStatus()))
        {
            throw new ServiceException("进行中的维修工单不能删除（当前状态：" + repairStatusText(repair.getStatus())
                    + "）；只能删除待派单、已完成或已取消的记录");
        }
    }

    private LabRepair requireRepair(Long repairId)
    {
        if (repairId == null)
        {
            throw new ServiceException("维修工单ID不能为空");
        }
        LabRepair repair = labRepairMapper.selectLabRepairById(repairId);
        if (repair == null)
        {
            throw new ServiceException("维修工单不存在");
        }
        return repair;
    }

    private String generateNo(String prefix)
    {
        return prefix + new SimpleDateFormat("yyyyMMddHHmmssSSS").format(new Date())
                + ThreadLocalRandom.current().nextInt(100, 1000);
    }

    private String repairStatusText(String status)
    {
        if ("0".equals(status))
        {
            return "待派单";
        }
        if ("1".equals(status))
        {
            return "维修中";
        }
        if ("2".equals(status))
        {
            return "待验收";
        }
        if ("3".equals(status))
        {
            return "已完成";
        }
        if ("4".equals(status))
        {
            return "已取消";
        }
        return StringUtils.defaultString(status, "未知");
    }
}
