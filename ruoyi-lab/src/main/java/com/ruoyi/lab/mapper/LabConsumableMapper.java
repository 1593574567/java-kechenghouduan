package com.ruoyi.lab.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.lab.domain.LabConsumable;

/**
 * 实验室耗材库存 数据层
 *
 * @author ruoyi-langchain4j course design
 */
public interface LabConsumableMapper
{
    LabConsumable selectLabConsumableById(Long consumableId);

    LabConsumable selectLabConsumableByCode(String consumableCode);

    List<LabConsumable> selectLabConsumableList(LabConsumable consumable);

    int insertLabConsumable(LabConsumable consumable);

    int updateLabConsumable(LabConsumable consumable);

    int deleteLabConsumableById(Long consumableId);

    int deleteLabConsumableByIds(Long[] consumableIds);

    /** 入库：库存增加 */
    int increaseStock(@Param("consumableId") Long consumableId, @Param("quantity") Integer quantity);

    /** 出库：库存减少（SQL 中校验 stock >= quantity，返回 0 表示库存不足） */
    int decreaseStock(@Param("consumableId") Long consumableId, @Param("quantity") Integer quantity);
}
