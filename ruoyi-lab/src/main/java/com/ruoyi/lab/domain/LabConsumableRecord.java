package com.ruoyi.lab.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 实验室耗材出入库记录对象 lab_consumable_record
 *
 * @author ruoyi-langchain4j course design
 */
public class LabConsumableRecord extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 记录ID */
    private Long recordId;

    /** 耗材ID */
    private Long consumableId;

    /** 耗材名称（关联查询字段） */
    @Excel(name = "耗材名称")
    private String consumableName;

    /** 类型（1入库 2出库） */
    @Excel(name = "类型", readConverterExp = "1=入库,2=出库")
    private String recordType;

    /** 数量 */
    @Excel(name = "数量")
    private Integer quantity;

    /** 操作人 */
    @Excel(name = "操作人")
    private String operatorName;

    /** 操作时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Excel(name = "操作时间", width = 20, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date recordTime;

    public Long getRecordId()
    {
        return recordId;
    }

    public void setRecordId(Long recordId)
    {
        this.recordId = recordId;
    }

    public Long getConsumableId()
    {
        return consumableId;
    }

    public void setConsumableId(Long consumableId)
    {
        this.consumableId = consumableId;
    }

    public String getConsumableName()
    {
        return consumableName;
    }

    public void setConsumableName(String consumableName)
    {
        this.consumableName = consumableName;
    }

    public String getRecordType()
    {
        return recordType;
    }

    public void setRecordType(String recordType)
    {
        this.recordType = recordType;
    }

    public Integer getQuantity()
    {
        return quantity;
    }

    public void setQuantity(Integer quantity)
    {
        this.quantity = quantity;
    }

    public String getOperatorName()
    {
        return operatorName;
    }

    public void setOperatorName(String operatorName)
    {
        this.operatorName = operatorName;
    }

    public Date getRecordTime()
    {
        return recordTime;
    }

    public void setRecordTime(Date recordTime)
    {
        this.recordTime = recordTime;
    }

    @Override
    public String toString()
    {
        return "LabConsumableRecord{recordId=" + recordId + ", consumableId=" + consumableId + ", recordType='"
                + recordType + "', quantity=" + quantity + ", operatorName='" + operatorName + "'}";
    }
}
