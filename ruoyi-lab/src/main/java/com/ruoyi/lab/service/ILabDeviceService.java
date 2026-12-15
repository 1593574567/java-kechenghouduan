package com.ruoyi.lab.service;

import java.util.List;
import com.ruoyi.lab.domain.LabDevice;

/**
 * 实验室设备台账 服务层
 *
 * @author ruoyi-langchain4j course design
 */
public interface ILabDeviceService
{
    LabDevice selectLabDeviceById(Long deviceId);

    LabDevice selectLabDeviceByCode(String deviceCode);

    List<LabDevice> selectLabDeviceList(LabDevice device);

    int insertLabDevice(LabDevice device);

    int updateLabDevice(LabDevice device);

    int deleteLabDeviceById(Long deviceId);

    int deleteLabDeviceByIds(Long[] deviceIds);
}
