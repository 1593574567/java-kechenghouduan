package com.ruoyi.lab.mapper;

import java.util.List;
import java.util.Map;
import com.ruoyi.lab.domain.LabRepair;

/**
 * 实验室设备维修工单 数据层
 *
 * @author ruoyi-langchain4j course design
 */
public interface LabRepairMapper
{
    LabRepair selectLabRepairById(Long repairId);

    List<LabRepair> selectLabRepairList(LabRepair repair);

    int insertLabRepair(LabRepair repair);

    int updateLabRepair(LabRepair repair);

    int deleteLabRepairById(Long repairId);

    int deleteLabRepairByIds(Long[] repairIds);

    /** 按月统计维修工单数量（仪表盘趋势图） */
    List<Map<String, Object>> selectRepairMonthStats();
}
