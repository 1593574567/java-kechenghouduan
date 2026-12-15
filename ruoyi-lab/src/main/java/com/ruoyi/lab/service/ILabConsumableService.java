package com.ruoyi.lab.service;

import java.util.List;
import com.ruoyi.lab.domain.LabConsumable;
import com.ruoyi.lab.domain.LabConsumableRecord;

/**
 * 实验室耗材库存 服务层
 *
 * @author ruoyi-langchain4j course design
 */
public interface ILabConsumableService
{
    LabConsumable selectLabConsumableById(Long consumableId);

    LabConsumable selectLabConsumableByCode(String consumableCode);

    List<LabConsumable> selectLabConsumableList(LabConsumable consumable);

    int insertLabConsumable(LabConsumable consumable);

    int updateLabConsumable(LabConsumable consumable);

    int deleteLabConsumableById(Long consumableId);

    int deleteLabConsumableByIds(Long[] consumableIds);

    /** 入库：增加库存并写入出入库记录 */
    void stockIn(Long consumableId, Integer quantity, String remark, String operator);

    /** 出库：校验库存后减少库存并写入出入库记录 */
    void stockOut(Long consumableId, Integer quantity, String remark, String operator);

    /** 查询出入库记录 */
    List<LabConsumableRecord> selectLabConsumableRecordList(LabConsumableRecord record);
}
