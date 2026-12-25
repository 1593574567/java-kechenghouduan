package com.ruoyi.lab.service;

import java.util.List;
import com.ruoyi.lab.domain.LabInspection;

/**
 * 实验室设备巡检记录 服务层
 *
 * @author ruoyi-langchain4j course design
 */
public interface ILabInspectionService
{
    LabInspection selectLabInspectionById(Long inspectionId);

    List<LabInspection> selectLabInspectionList(LabInspection inspection);

    int insertLabInspection(LabInspection inspection);

    int updateLabInspection(LabInspection inspection);

    int deleteLabInspectionById(Long inspectionId);

    int deleteLabInspectionByIds(Long[] inspectionIds);

    /** 处理异常巡检记录：待处理 -> 已处理 */
    void handleInspection(Long inspectionId, String handleRemark, String operator);

    /** 待处理异常巡检数量（用于首页概览） */
    int countPendingInspection();
}
