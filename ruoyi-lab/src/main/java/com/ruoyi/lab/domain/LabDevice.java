package com.ruoyi.lab.domain;

import java.util.Date;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 实验室设备台账对象 lab_device
 *
 * @author ruoyi-langchain4j course design
 */
public class LabDevice extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 设备ID */
    private Long deviceId;

    /** 设备编号 */
    @Excel(name = "设备编号")
    private String deviceCode;

    /** 设备名称 */
    @Excel(name = "设备名称")
    private String deviceName;

    /** 设备类型（字典 lab_device_type） */
    @Excel(name = "设备类型", readConverterExp = "0=仪器仪表,1=通用设备,2=其他")
    private String deviceType;

    /** 型号 */
    @Excel(name = "型号")
    private String model;

    /** 规格参数 */
    @Excel(name = "规格参数")
    private String spec;

    /** 存放位置 */
    @Excel(name = "存放位置")
    private String location;

    /** 设备状态（0在库 1借出 2维修中 3报废） */
    @Excel(name = "设备状态", readConverterExp = "0=在库,1=借出,2=维修中,3=报废")
    private String status;

    /** 保管人 */
    @Excel(name = "保管人")
    private String keeper;

    /** 购入日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "购入日期", width = 20, dateFormat = "yyyy-MM-dd")
    private Date purchaseDate;

    public Long getDeviceId()
    {
        return deviceId;
    }

    public void setDeviceId(Long deviceId)
    {
        this.deviceId = deviceId;
    }

    @NotBlank(message = "设备编号不能为空")
    @Size(max = 50, message = "设备编号不能超过50个字符")
    public String getDeviceCode()
    {
        return deviceCode;
    }

    public void setDeviceCode(String deviceCode)
    {
        this.deviceCode = deviceCode;
    }

    @NotBlank(message = "设备名称不能为空")
    @Size(max = 100, message = "设备名称不能超过100个字符")
    public String getDeviceName()
    {
        return deviceName;
    }

    public void setDeviceName(String deviceName)
    {
        this.deviceName = deviceName;
    }

    public String getDeviceType()
    {
        return deviceType;
    }

    public void setDeviceType(String deviceType)
    {
        this.deviceType = deviceType;
    }

    public String getModel()
    {
        return model;
    }

    public void setModel(String model)
    {
        this.model = model;
    }

    public String getSpec()
    {
        return spec;
    }

    public void setSpec(String spec)
    {
        this.spec = spec;
    }

    public String getLocation()
    {
        return location;
    }

    public void setLocation(String location)
    {
        this.location = location;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getKeeper()
    {
        return keeper;
    }

    public void setKeeper(String keeper)
    {
        this.keeper = keeper;
    }

    public Date getPurchaseDate()
    {
        return purchaseDate;
    }

    public void setPurchaseDate(Date purchaseDate)
    {
        this.purchaseDate = purchaseDate;
    }

    @Override
    public String toString()
    {
        return "LabDevice{deviceId=" + deviceId + ", deviceCode='" + deviceCode + "', deviceName='" + deviceName
                + "', status='" + status + "'}";
    }
}
