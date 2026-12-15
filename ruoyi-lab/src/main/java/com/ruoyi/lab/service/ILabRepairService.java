package com.ruoyi.lab.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.lab.domain.LabRepair;

/**
 * 实验室设备维修工单 服务层
 *
 * @author ruoyi-langchain4j course design
 */
public interface ILabRepairService
{
    LabRepair selectLabRepairById(Long repairId);

    List<LabRepair> selectLabRepairList(LabRepair repair);

    int insertLabRepair(LabRepair repair);

    int updateLabRepair(LabRepair repair);

    int deleteLabRepairById(Long repairId);

    int deleteLabRepairByIds(Long[] repairIds);

    /** 派单：待派单 -> 维修中，设备状态 -> 维修中 */
    void assignLabRepair(Long repairId, String assignee, String operator);

    /** 完成维修：维修中 -> 待验收 */
    void finishLabRepair(Long repairId, String repairResult, String operator);

    /** 验收：待验收 -> 已完成（通过）或 -> 维修中（不通过） */
    void acceptLabRepair(Long repairId, boolean accepted, String acceptRemark, String operator);

    /** 取消工单：待派单 -> 已取消 */
    void cancelLabRepair(Long repairId, String operator);

    /** 按月统计维修工单数量 */
    List<Map<String, Object>> selectRepairMonthStats();
}
