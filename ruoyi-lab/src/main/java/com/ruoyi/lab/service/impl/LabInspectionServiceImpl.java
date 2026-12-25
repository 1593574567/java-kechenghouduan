package com.ruoyi.lab.service.impl;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.lab.domain.LabInspection;
import com.ruoyi.lab.mapper.LabDeviceMapper;
import com.ruoyi.lab.mapper.LabInspectionMapper;
import com.ruoyi.lab.service.ILabInspectionService;

/**
 * 实验室设备巡检记录 服务层实现
 *
 * @author ruoyi-langchain4j course design
 */
@Service
public class LabInspectionServiceImpl implements ILabInspectionService
{
    private static final List<String> INSPECTION_RESULTS = Arrays.asList("0", "1");

    @Autowired
    private LabInspectionMapper labInspectionMapper;

    @Autowired
    private LabDeviceMapper labDeviceMapper;

    @Override
    public LabInspection selectLabInspectionById(Long inspectionId)
    {
        return labInspectionMapper.selectLabInspectionById(inspectionId);
    }

    @Override
    public List<LabInspection> selectLabInspectionList(LabInspection inspection)
    {
        return labInspectionMapper.selectLabInspectionList(inspection);
    }

    @Override
    public int insertLabInspection(LabInspection inspection)
    {
        validateDevice(inspection.getDeviceId());
        String result = StringUtils.isBlank(inspection.getResult()) ? "0" : inspection.getResult();
        validateResult(result);
        inspection.setResult(result);
        if ("1".equals(result))
        {
            if (StringUtils.isBlank(inspection.getIssueDesc()))
            {
                throw new ServiceException("异常巡检必须填写异常描述");
            }
            inspection.setHandleStatus("0");
        }
        else
        {
            inspection.setIssueDesc("");
            inspection.setHandleStatus("1");
        }
        if (inspection.getInspectTime() == null)
        {
            inspection.setInspectTime(new Date());
        }
        if (StringUtils.isBlank(inspection.getInspector()))
        {
            throw new ServiceException("巡检人不能为空");
        }
        inspection.setInspectionNo(generateNo("XJ"));
        if (StringUtils.isBlank(inspection.getCreateBy()))
        {
            inspection.setCreateBy("system");
        }
        return labInspectionMapper.insertLabInspection(inspection);
    }

    @Override
    public int updateLabInspection(LabInspection inspection)
    {
        if (inspection.getInspectionId() == null)
        {
            throw new ServiceException("巡检记录ID不能为空");
        }
        LabInspection old = labInspectionMapper.selectLabInspectionById(inspection.getInspectionId());
        if (old == null)
        {
            throw new ServiceException("巡检记录不存在");
        }
        if (inspection.getDeviceId() != null)
        {
            validateDevice(inspection.getDeviceId());
        }
        String oldResult = old.getResult();
        String newResult = StringUtils.isBlank(inspection.getResult()) ? oldResult : inspection.getResult();
        validateResult(newResult);
        if ("1".equals(newResult))
        {
            String desc = StringUtils.isNotBlank(inspection.getIssueDesc()) ? inspection.getIssueDesc() : old.getIssueDesc();
            if (StringUtils.isBlank(desc))
            {
                throw new ServiceException("异常巡检必须填写异常描述");
            }
        }
        else
        {
            inspection.setHandleStatus("1");
        }
        // 正常记录改为异常时进入待处理；异常记录之间修改不改变已处理状态。
        if ("1".equals(newResult) && !"1".equals(oldResult))
        {
            inspection.setHandleStatus("0");
        }
        return labInspectionMapper.updateLabInspection(inspection);
    }

    @Override
    public int deleteLabInspectionById(Long inspectionId)
    {
        return labInspectionMapper.deleteLabInspectionById(inspectionId);
    }

    @Override
    public int deleteLabInspectionByIds(Long[] inspectionIds)
    {
        return labInspectionMapper.deleteLabInspectionByIds(inspectionIds);
    }

    @Override
    public void handleInspection(Long inspectionId, String handleRemark, String operator)
    {
        LabInspection inspection = labInspectionMapper.selectLabInspectionById(inspectionId);
        if (inspection == null)
        {
            throw new ServiceException("巡检记录不存在");
        }
        if (!"1".equals(inspection.getResult()))
        {
            throw new ServiceException("正常巡检记录无需处理");
        }
        if ("1".equals(inspection.getHandleStatus()))
        {
            throw new ServiceException("该异常巡检已处理");
        }
        if (StringUtils.isBlank(handleRemark))
        {
            throw new ServiceException("请填写处理说明");
        }
        int rows = labInspectionMapper.handleInspection(inspectionId, handleRemark.trim(), operator);
        if (rows == 0)
        {
            throw new ServiceException("该异常巡检已处理或状态已变化");
        }
    }

    @Override
    public int countPendingInspection()
    {
        return labInspectionMapper.selectPendingInspectionCount();
    }

    private void validateDevice(Long deviceId)
    {
        if (deviceId == null)
        {
            throw new ServiceException("请选择巡检设备");
        }
        if (labDeviceMapper.selectLabDeviceById(deviceId) == null)
        {
            throw new ServiceException("巡检设备不存在");
        }
    }

    private void validateResult(String result)
    {
        if (!INSPECTION_RESULTS.contains(result))
        {
            throw new ServiceException("非法的巡检结果");
        }
    }

    private String generateNo(String prefix)
    {
        return prefix + new SimpleDateFormat("yyyyMMddHHmmssSSS").format(new Date())
                + ThreadLocalRandom.current().nextInt(100, 1000);
    }
}
