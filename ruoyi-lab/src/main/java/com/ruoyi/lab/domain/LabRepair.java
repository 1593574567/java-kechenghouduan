package com.ruoyi.lab.domain;

import java.util.Date;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 实验室设备维修工单对象 lab_repair
 *
 * 状态流转：0 待派单 -> 1 维修中 -> 2 待验收 -> 3 已完成
 *          0 待派单 -> 4 已取消；验收不通过时 2 -> 1
 *
 * @author ruoyi-langchain4j course design
 */
public class LabRepair extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 维修工单ID */
    private Long repairId;

    /** 维修单号 */
    @Excel(name = "维修单号")
    private String repairNo;

    /** 设备ID */
    @NotNull(message = "请选择报修设备")
    private Long deviceId;

    /** 设备编号（关联查询字段） */
    @Excel(name = "设备编号")
    private String deviceCode;

    /** 设备名称（关联查询字段） */
    @Excel(name = "设备名称")
    private String deviceName;

    /** 报修人ID */
    private Long reporterId;

    /** 报修人姓名 */
    @Excel(name = "报修人")
    private String reporterName;

    /** 故障描述 */
    @Excel(name = "故障描述")
    private String faultDesc;

    /** 故障等级（1一般 2严重 3紧急） */
    @Excel(name = "故障等级", readConverterExp = "1=一般,2=严重,3=紧急")
    private String faultLevel;

    /** 状态（0待派单 1维修中 2待验收 3已完成 4已取消） */
    @Excel(name = "状态", readConverterExp = "0=待派单,1=维修中,2=待验收,3=已完成,4=已取消")
    private String status;

    /** 维修人账号 */
    @Excel(name = "维修人")
    private String assignee;

    /** 派单时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date assignTime;

    /** 维修结果 */
    private String repairResult;

    /** 维修完成时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date finishTime;

    /** 验收时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date acceptTime;

    /** 验收意见 */
    private String acceptRemark;

    public Long getRepairId()
    {
        return repairId;
    }

    public void setRepairId(Long repairId)
    {
        this.repairId = repairId;
    }

    public String getRepairNo()
    {
        return repairNo;
    }

    public void setRepairNo(String repairNo)
    {
        this.repairNo = repairNo;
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

    public Long getReporterId()
    {
        return reporterId;
    }

    public void setReporterId(Long reporterId)
    {
        this.reporterId = reporterId;
    }

    public String getReporterName()
    {
        return reporterName;
    }

    public void setReporterName(String reporterName)
    {
        this.reporterName = reporterName;
    }

    @NotBlank(message = "故障描述不能为空")
    @Size(max = 1000, message = "故障描述不能超过1000个字符")
    public String getFaultDesc()
    {
        return faultDesc;
    }

    public void setFaultDesc(String faultDesc)
    {
        this.faultDesc = faultDesc;
    }

    public String getFaultLevel()
    {
        return faultLevel;
    }

    public void setFaultLevel(String faultLevel)
    {
        this.faultLevel = faultLevel;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getAssignee()
    {
        return assignee;
    }

    public void setAssignee(String assignee)
    {
        this.assignee = assignee;
    }

    public Date getAssignTime()
    {
        return assignTime;
    }

    public void setAssignTime(Date assignTime)
    {
        this.assignTime = assignTime;
    }

    public String getRepairResult()
    {
        return repairResult;
    }

    public void setRepairResult(String repairResult)
    {
        this.repairResult = repairResult;
    }

    public Date getFinishTime()
    {
        return finishTime;
    }

    public void setFinishTime(Date finishTime)
    {
        this.finishTime = finishTime;
    }

    public Date getAcceptTime()
    {
        return acceptTime;
    }

    public void setAcceptTime(Date acceptTime)
    {
        this.acceptTime = acceptTime;
    }

    public String getAcceptRemark()
    {
        return acceptRemark;
    }

    public void setAcceptRemark(String acceptRemark)
    {
        this.acceptRemark = acceptRemark;
    }

    @Override
    public String toString()
    {
        return "LabRepair{repairId=" + repairId + ", repairNo='" + repairNo + "', deviceId=" + deviceId
                + ", reporterId=" + reporterId + ", status='" + status + "'}";
    }
}
