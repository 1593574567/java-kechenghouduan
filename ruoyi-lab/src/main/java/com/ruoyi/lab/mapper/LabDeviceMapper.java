package com.ruoyi.lab.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.lab.domain.LabDevice;

/**
 * 实验室设备台账 数据层
 *
 * @author ruoyi-langchain4j course design
 */
public interface LabDeviceMapper
{
    /** 通过ID查询设备 */
    LabDevice selectLabDeviceById(Long deviceId);

    /** 通过设备编号查询设备（AI 工具按编号查询使用） */
    LabDevice selectLabDeviceByCode(String deviceCode);

    /** 查询设备列表 */
    List<LabDevice> selectLabDeviceList(LabDevice device);

    /** 新增设备 */
    int insertLabDevice(LabDevice device);

    /** 修改设备 */
    int updateLabDevice(LabDevice device);

    /** 删除设备 */
    int deleteLabDeviceById(Long deviceId);

    /** 批量删除设备 */
    int deleteLabDeviceByIds(Long[] deviceIds);

    /** 仅更新设备状态（借用/维修流程内部调用） */
    int updateLabDeviceStatus(@Param("deviceId") Long deviceId, @Param("status") String status);
}
