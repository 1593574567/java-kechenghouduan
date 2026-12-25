package com.ruoyi.lab.domain;

import java.util.Date;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 实验室设备巡检记录对象 lab_inspection
 *
 * 巡检结果：0 正常，1 异常；异常记录处理状态：0 待处理，1 已处理（正常记录默认为已处理）。
 *
 * @author ruoyi-langchain4j course design
 */
public class LabInspection extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 巡检记录ID */
    private Long inspectionId;

    /** 巡检单号 */
    @Excel(name = "巡检单号")
    private String inspectionNo;

    /** 设备ID */
    @NotNull(message = "请选择巡检设备")
    private Long deviceId;

    /** 设备编号（关联查询字段） */
    @Excel(name = "设备编号")
    private String deviceCode;

    /** 设备名称（关联查询字段） */
    @Excel(name = "设备名称")
    private String deviceName;

    /** 巡检人 */
    @Excel(name = "巡检人")
    private String inspector;

    /** 巡检时间 */
    @Excel(name = "巡检时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date inspectTime;

    /** 巡检结果（0正常 1异常） */
    @Excel(name = "巡检结果", readConverterExp = "0=正常,1=异常")
    private String result;

    /** 异常描述 */
    @Excel(name = "异常描述")
    @Size(max = 500, message = "异常描述不能超过500个字符")
    private String issueDesc;

    /** 处理状态（0待处理 1已处理） */
    @Excel(name = "处理状态", readConverterExp = "0=待处理,1=已处理")
    private String handleStatus;

    /** 处理说明 */
    @Excel(name = "处理说明")
    @Size(max = 500, message = "处理说明不能超过500个字符")
    private String handleRemark;

    /** 处理人 */
    @Excel(name = "处理人")
    private String handleBy;

    /** 处理时间 */
    @Excel(name = "处理时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date handleTime;

    public Long getInspectionId()
    {
        return inspectionId;
    }

    public void setInspectionId(Long inspectionId)
    {
        this.inspectionId = inspectionId;
    }

    public String getInspectionNo()
    {
        return inspectionNo;
    }

    public void setInspectionNo(String inspectionNo)
    {
        this.inspectionNo = inspectionNo;
    }

    public Long getDeviceId()
    {
        return deviceId;
    }

    public void setDeviceId(Long deviceId)
    {
        this.deviceId = deviceId;
    }

    public String getDeviceCode()
    {
        return deviceCode;
    }

    public void setDeviceCode(String deviceCode)
    {
        this.deviceCode = deviceCode;
    }

    public String getDeviceName()
    {
        return deviceName;
    }

    public void setDeviceName(String deviceName)
    {
        this.deviceName = deviceName;
    }

    public String getInspector()
    {
        return inspector;
    }

    public void setInspector(String inspector)
    {
        this.inspector = inspector;
    }

    public Date getInspectTime()
    {
        return inspectTime;
    }

    public void setInspectTime(Date inspectTime)
    {
        this.inspectTime = inspectTime;
    }

    public String getResult()
    {
        return result;
    }

    public void setResult(String result)
    {
        this.result = result;
    }

    public String getIssueDesc()
    {
        return issueDesc;
    }

    public void setIssueDesc(String issueDesc)
    {
        this.issueDesc = issueDesc;
    }

    public String getHandleStatus()
    {
        return handleStatus;
    }

    public void setHandleStatus(String handleStatus)
    {
        this.handleStatus = handleStatus;
    }

    public String getHandleRemark()
    {
        return handleRemark;
    }

    public void setHandleRemark(String handleRemark)
    {
        this.handleRemark = handleRemark;
    }

    public String getHandleBy()
    {
        return handleBy;
    }

    public void setHandleBy(String handleBy)
    {
        this.handleBy = handleBy;
    }

    public Date getHandleTime()
    {
        return handleTime;
    }

    public void setHandleTime(Date handleTime)
    {
        this.handleTime = handleTime;
    }

}
