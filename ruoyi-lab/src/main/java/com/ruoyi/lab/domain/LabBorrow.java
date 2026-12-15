package com.ruoyi.lab.domain;

import java.util.Date;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 实验室设备借用申请对象 lab_borrow
 *
 * 状态流转：0 待审批 -> 1 已批准 -> 2 已借出 -> 3 已归还
 *          0 待审批 -> 4 已驳回 / 5 已取消
 *
 * @author ruoyi-langchain4j course design
 */
public class LabBorrow extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 借用申请ID */
    private Long borrowId;

    /** 申请单号 */
    @Excel(name = "申请单号")
    private String applyNo;

    /** 设备ID */
    @NotNull(message = "请选择借用设备")
    private Long deviceId;

    /** 设备编号（关联查询字段） */
    @Excel(name = "设备编号")
    private String deviceCode;

    /** 设备名称（关联查询字段） */
    @Excel(name = "设备名称")
    private String deviceName;

    /** 申请人ID */
    private Long applicantId;

    /** 申请人姓名 */
    @Excel(name = "申请人")
    private String applicantName;

    /** 借用事由 */
    @Excel(name = "借用事由")
    private String borrowReason;

    /** 预计借出时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Excel(name = "预计借出时间", width = 20, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date startTime;

    /** 预计归还时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Excel(name = "预计归还时间", width = 20, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date endTime;

    /** 状态（0待审批 1已批准 2已借出 3已归还 4已驳回 5已取消） */
    @Excel(name = "状态", readConverterExp = "0=待审批,1=已批准,2=已借出,3=已归还,4=已驳回,5=已取消")
    private String status;

    /** 审批人 */
    @Excel(name = "审批人")
    private String approveBy;

    /** 审批时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date approveTime;

    /** 审批意见 */
    private String approveRemark;

    /** 实际归还时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Excel(name = "实际归还时间", width = 20, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date returnTime;

    public Long getBorrowId()
    {
        return borrowId;
    }

    public void setBorrowId(Long borrowId)
    {
        this.borrowId = borrowId;
    }

    public String getApplyNo()
    {
        return applyNo;
    }

    public void setApplyNo(String applyNo)
    {
        this.applyNo = applyNo;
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

    public Long getApplicantId()
    {
        return applicantId;
    }

    public void setApplicantId(Long applicantId)
    {
        this.applicantId = applicantId;
    }

    public String getApplicantName()
    {
        return applicantName;
    }

    public void setApplicantName(String applicantName)
    {
        this.applicantName = applicantName;
    }

    @NotBlank(message = "借用事由不能为空")
    @Size(max = 500, message = "借用事由不能超过500个字符")
    public String getBorrowReason()
    {
        return borrowReason;
    }

    public void setBorrowReason(String borrowReason)
    {
        this.borrowReason = borrowReason;
    }

    public Date getStartTime()
    {
        return startTime;
    }

    public void setStartTime(Date startTime)
    {
        this.startTime = startTime;
    }

    public Date getEndTime()
    {
        return endTime;
    }

    public void setEndTime(Date endTime)
    {
        this.endTime = endTime;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getApproveBy()
    {
        return approveBy;
    }

    public void setApproveBy(String approveBy)
    {
        this.approveBy = approveBy;
    }

    public Date getApproveTime()
    {
        return approveTime;
    }

    public void setApproveTime(Date approveTime)
    {
        this.approveTime = approveTime;
    }

    public String getApproveRemark()
    {
        return approveRemark;
    }

    public void setApproveRemark(String approveRemark)
    {
        this.approveRemark = approveRemark;
    }

    public Date getReturnTime()
    {
        return returnTime;
    }

    public void setReturnTime(Date returnTime)
    {
        this.returnTime = returnTime;
    }

    @Override
    public String toString()
    {
        return "LabBorrow{borrowId=" + borrowId + ", applyNo='" + applyNo + "', deviceId=" + deviceId
                + ", applicantId=" + applicantId + ", status='" + status + "'}";
    }
}
