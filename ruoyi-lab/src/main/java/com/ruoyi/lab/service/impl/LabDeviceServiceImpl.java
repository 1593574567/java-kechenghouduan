package com.ruoyi.lab.service.impl;

import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.lab.domain.LabDevice;
import com.ruoyi.lab.mapper.LabDeviceMapper;
import com.ruoyi.lab.service.ILabDeviceService;

/**
 * 实验室设备台账 服务层实现
 *
 * @author ruoyi-langchain4j course design
 */
@Service
public class LabDeviceServiceImpl implements ILabDeviceService
{
    private static final List<String> DEVICE_STATUS = Arrays.asList("0", "1", "2", "3");

    @Autowired
    private LabDeviceMapper labDeviceMapper;

    @Override
    public LabDevice selectLabDeviceById(Long deviceId)
    {
        return labDeviceMapper.selectLabDeviceById(deviceId);
    }

    @Override
    public LabDevice selectLabDeviceByCode(String deviceCode)
    {
        if (StringUtils.isBlank(deviceCode))
        {
            return null;
        }
        return labDeviceMapper.selectLabDeviceByCode(deviceCode.trim());
    }

    @Override
    public List<LabDevice> selectLabDeviceList(LabDevice device)
    {
        return labDeviceMapper.selectLabDeviceList(device);
    }

    @Override
    public int insertLabDevice(LabDevice device)
    {
        if (StringUtils.isBlank(device.getDeviceCode()) || StringUtils.isBlank(device.getDeviceName()))
        {
            throw new ServiceException("设备编号和设备名称不能为空");
        }
        if (labDeviceMapper.selectLabDeviceByCode(device.getDeviceCode()) != null)
        {
            throw new ServiceException("设备编号已存在：" + device.getDeviceCode());
        }
        if (StringUtils.isBlank(device.getStatus()))
        {
            device.setStatus("0");
        }
        if (!DEVICE_STATUS.contains(device.getStatus()))
        {
            throw new ServiceException("非法的设备状态");
        }
        if (StringUtils.isBlank(device.getDeviceType()))
        {
            device.setDeviceType("0");
        }
        if (StringUtils.isBlank(device.getCreateBy()))
        {
            device.setCreateBy("system");
        }
        return labDeviceMapper.insertLabDevice(device);
    }

    @Override
    public int updateLabDevice(LabDevice device)
    {
        if (device.getDeviceId() == null)
        {
            throw new ServiceException("设备ID不能为空");
        }
        LabDevice old = labDeviceMapper.selectLabDeviceById(device.getDeviceId());
        if (old == null)
        {
            throw new ServiceException("设备不存在");
        }
        if (StringUtils.isNotBlank(device.getDeviceCode()) && !device.getDeviceCode().equals(old.getDeviceCode()))
        {
            LabDevice sameCode = labDeviceMapper.selectLabDeviceByCode(device.getDeviceCode());
            if (sameCode != null && !sameCode.getDeviceId().equals(device.getDeviceId()))
            {
                throw new ServiceException("设备编号已存在：" + device.getDeviceCode());
            }
        }
        if (StringUtils.isNotBlank(device.getStatus()) && !DEVICE_STATUS.contains(device.getStatus()))
        {
            throw new ServiceException("非法的设备状态");
        }
        return labDeviceMapper.updateLabDevice(device);
    }

    @Override
    public int deleteLabDeviceById(Long deviceId)
    {
        return labDeviceMapper.deleteLabDeviceById(deviceId);
    }

    @Override
    public int deleteLabDeviceByIds(Long[] deviceIds)
    {
        return labDeviceMapper.deleteLabDeviceByIds(deviceIds);
    }
}
