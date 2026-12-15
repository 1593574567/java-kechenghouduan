package com.ruoyi.lab.domain;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 实验室耗材库存对象 lab_consumable
 *
 * 库存数量只允许通过入库/出库单接口变更，编辑库存时必须保证审计记录。
 *
 * @author ruoyi-langchain4j course design
 */
public class LabConsumable extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 耗材ID */
    private Long consumableId;

    /** 耗材编号 */
    @Excel(name = "耗材编号")
    private String consumableCode;

    /** 耗材名称 */
    @Excel(name = "耗材名称")
    private String consumableName;

    /** 耗材分类 */
    @Excel(name = "耗材分类")
    private String category;

    /** 规格 */
    @Excel(name = "规格")
    private String spec;

    /** 单位 */
    @Excel(name = "单位")
    private String unit;

    /** 当前库存 */
    @Excel(name = "当前库存")
    private Integer stock;

    /** 最低库存预警值 */
    @Excel(name = "最低库存")
    private Integer minStock;

    /** 存放位置 */
    @Excel(name = "存放位置")
    private String location;

    public Long getConsumableId()
    {
        return consumableId;
    }

    public void setConsumableId(Long consumableId)
    {
        this.consumableId = consumableId;
    }

    @NotBlank(message = "耗材编号不能为空")
    @Size(max = 50, message = "耗材编号不能超过50个字符")
    public String getConsumableCode()
    {
        return consumableCode;
    }

    public void setConsumableCode(String consumableCode)
    {
        this.consumableCode = consumableCode;
    }

    @NotBlank(message = "耗材名称不能为空")
    @Size(max = 100, message = "耗材名称不能超过100个字符")
    public String getConsumableName()
    {
        return consumableName;
    }

    public void setConsumableName(String consumableName)
    {
        this.consumableName = consumableName;
    }

    public String getCategory()
    {
        return category;
    }

    public void setCategory(String category)
    {
        this.category = category;
    }

    public String getSpec()
    {
        return spec;
    }

    public void setSpec(String spec)
    {
        this.spec = spec;
    }

    public String getUnit()
    {
        return unit;
    }

    public void setUnit(String unit)
    {
        this.unit = unit;
    }

    @NotNull(message = "库存不能为空")
    @Min(value = 0, message = "库存不能小于0")
    public Integer getStock()
    {
        return stock;
    }

    public void setStock(Integer stock)
    {
        this.stock = stock;
    }

    @NotNull(message = "最低库存不能为空")
    @Min(value = 0, message = "最低库存不能小于0")
    public Integer getMinStock()
    {
        return minStock;
    }

    public void setMinStock(Integer minStock)
    {
        this.minStock = minStock;
    }

    public String getLocation()
    {
        return location;
    }

    public void setLocation(String location)
    {
        this.location = location;
    }

    @Override
    public String toString()
    {
        return "LabConsumable{consumableId=" + consumableId + ", consumableCode='" + consumableCode
                + "', consumableName='" + consumableName + "', stock=" + stock + ", minStock=" + minStock + "}";
    }
}
