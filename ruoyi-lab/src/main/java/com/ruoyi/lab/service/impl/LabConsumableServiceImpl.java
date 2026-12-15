package com.ruoyi.lab.service.impl;

import java.util.Date;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.lab.domain.LabConsumable;
import com.ruoyi.lab.domain.LabConsumableRecord;
import com.ruoyi.lab.mapper.LabConsumableMapper;
import com.ruoyi.lab.mapper.LabConsumableRecordMapper;
import com.ruoyi.lab.service.ILabConsumableService;

/**
 * 实验室耗材库存 服务层实现
 *
 * 库存只能通过 stockIn / stockOut 变更，并同步写入出入库记录，
 * 保证库存数量可追溯；编辑耗材信息时不允许直接改库存。
 *
 * @author ruoyi-langchain4j course design
 */
@Service
public class LabConsumableServiceImpl implements ILabConsumableService
{
    @Autowired
    private LabConsumableMapper labConsumableMapper;

    @Autowired
    private LabConsumableRecordMapper labConsumableRecordMapper;

    @Override
    public LabConsumable selectLabConsumableById(Long consumableId)
    {
        return labConsumableMapper.selectLabConsumableById(consumableId);
    }

    @Override
    public LabConsumable selectLabConsumableByCode(String consumableCode)
    {
        if (StringUtils.isBlank(consumableCode))
        {
            return null;
        }
        return labConsumableMapper.selectLabConsumableByCode(consumableCode.trim());
    }

    @Override
    public List<LabConsumable> selectLabConsumableList(LabConsumable consumable)
    {
        return labConsumableMapper.selectLabConsumableList(consumable);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertLabConsumable(LabConsumable consumable)
    {
        if (StringUtils.isBlank(consumable.getConsumableCode()) || StringUtils.isBlank(consumable.getConsumableName()))
        {
            throw new ServiceException("耗材编号和名称不能为空");
        }
        if (labConsumableMapper.selectLabConsumableByCode(consumable.getConsumableCode()) != null)
        {
            throw new ServiceException("耗材编号已存在：" + consumable.getConsumableCode());
        }
        if (consumable.getStock() == null)
        {
            consumable.setStock(0);
        }
        if (consumable.getMinStock() == null)
        {
            consumable.setMinStock(0);
        }
        if (consumable.getStock() < 0 || consumable.getMinStock() < 0)
        {
            throw new ServiceException("库存与预警值不能小于0");
        }
        if (StringUtils.isBlank(consumable.getUnit()))
        {
            consumable.setUnit("个");
        }
        if (StringUtils.isBlank(consumable.getCreateBy()))
        {
            consumable.setCreateBy("system");
        }
        int rows = labConsumableMapper.insertLabConsumable(consumable);
        if (rows > 0 && consumable.getConsumableId() != null && consumable.getStock() != null
                && consumable.getStock() > 0)
        {
            // 新增耗材时填写的初始库存也写入一条入库记录，保证库存变化可追溯
            saveRecord(consumable.getConsumableId(), "1", consumable.getStock(),
                    consumable.getCreateBy(), "期初入库");
        }
        return rows;
    }

    @Override
    public int updateLabConsumable(LabConsumable consumable)
    {
        if (consumable.getConsumableId() == null)
        {
            throw new ServiceException("耗材ID不能为空");
        }
        LabConsumable old = labConsumableMapper.selectLabConsumableById(consumable.getConsumableId());
        if (old == null)
        {
            throw new ServiceException("耗材不存在");
        }
        if (StringUtils.isNotBlank(consumable.getConsumableCode())
                && !consumable.getConsumableCode().equals(old.getConsumableCode()))
        {
            LabConsumable sameCode = labConsumableMapper.selectLabConsumableByCode(consumable.getConsumableCode());
            if (sameCode != null && !sameCode.getConsumableId().equals(consumable.getConsumableId()))
            {
                throw new ServiceException("耗材编号已存在：" + consumable.getConsumableCode());
            }
        }
        if (consumable.getMinStock() != null && consumable.getMinStock() < 0)
        {
            throw new ServiceException("最低库存不能小于0");
        }
        return labConsumableMapper.updateLabConsumable(consumable);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void stockIn(Long consumableId, Integer quantity, String remark, String operator)
    {
        validateStockArgs(consumableId, quantity);
        if (labConsumableMapper.increaseStock(consumableId, quantity) == 0)
        {
            throw new ServiceException("耗材不存在");
        }
        saveRecord(consumableId, "1", quantity, operator, remark);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void stockOut(Long consumableId, Integer quantity, String remark, String operator)
    {
        validateStockArgs(consumableId, quantity);
        if (labConsumableMapper.decreaseStock(consumableId, quantity) == 0)
        {
            throw new ServiceException("库存不足或耗材不存在，出库失败");
        }
        saveRecord(consumableId, "2", quantity, operator, remark);
    }

    @Override
    public List<LabConsumableRecord> selectLabConsumableRecordList(LabConsumableRecord record)
    {
        return labConsumableRecordMapper.selectLabConsumableRecordList(record);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteLabConsumableById(Long consumableId)
    {
        labConsumableRecordMapper.deleteLabConsumableRecordByConsumableId(consumableId);
        return labConsumableMapper.deleteLabConsumableById(consumableId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteLabConsumableByIds(Long[] consumableIds)
    {
        for (Long consumableId : consumableIds)
        {
            labConsumableRecordMapper.deleteLabConsumableRecordByConsumableId(consumableId);
        }
        return labConsumableMapper.deleteLabConsumableByIds(consumableIds);
    }

    private void validateStockArgs(Long consumableId, Integer quantity)
    {
        if (consumableId == null)
        {
            throw new ServiceException("耗材ID不能为空");
        }
        if (quantity == null || quantity <= 0)
        {
            throw new ServiceException("出入库数量必须大于0");
        }
        if (labConsumableMapper.selectLabConsumableById(consumableId) == null)
        {
            throw new ServiceException("耗材不存在");
        }
    }

    private void saveRecord(Long consumableId, String recordType, Integer quantity, String operator, String remark)
    {
        LabConsumableRecord record = new LabConsumableRecord();
        record.setConsumableId(consumableId);
        record.setRecordType(recordType);
        record.setQuantity(quantity);
        record.setOperatorName(StringUtils.isBlank(operator) ? "system" : operator);
        record.setRecordTime(new Date());
        record.setRemark(remark);
        record.setCreateBy(StringUtils.isBlank(operator) ? "system" : operator);
        labConsumableRecordMapper.insertLabConsumableRecord(record);
    }
}
