package com.ruoyi.lab.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.lab.domain.LabInspection;

/**
 * 实验室设备巡检记录 数据层
 *
 * @author ruoyi-langchain4j course design
 */
public interface LabInspectionMapper
{
    LabInspection selectLabInspectionById(Long inspectionId);

    List<LabInspection> selectLabInspectionList(LabInspection inspection);

    int insertLabInspection(LabInspection inspection);

    int updateLabInspection(LabInspection inspection);

    int deleteLabInspectionById(Long inspectionId);

    int deleteLabInspectionByIds(Long[] inspectionIds);

    int handleInspection(@Param("inspectionId") Long inspectionId,
                         @Param("handleRemark") String handleRemark,
                         @Param("handleBy") String handleBy);

    int selectPendingInspectionCount();
}
