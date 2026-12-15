package com.ruoyi.lab.mapper;

import java.util.List;
import com.ruoyi.lab.domain.LabConsumableRecord;

/**
 * 实验室耗材出入库记录 数据层
 *
 * @author ruoyi-langchain4j course design
 */
public interface LabConsumableRecordMapper
{
    int insertLabConsumableRecord(LabConsumableRecord record);

    List<LabConsumableRecord> selectLabConsumableRecordList(LabConsumableRecord record);

    int deleteLabConsumableRecordByConsumableId(Long consumableId);
}
