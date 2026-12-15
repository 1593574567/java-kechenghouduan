package com.ruoyi.ai.tool;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.spring.SpringUtils;
import com.ruoyi.lab.domain.LabBorrow;
import com.ruoyi.lab.domain.LabConsumable;
import com.ruoyi.lab.domain.LabDevice;
import com.ruoyi.lab.domain.LabRepair;
import com.ruoyi.lab.service.ILabBorrowService;
import com.ruoyi.lab.service.ILabConsumableService;
import com.ruoyi.lab.service.ILabDeviceService;
import com.ruoyi.lab.service.ILabRepairService;

/**
 * 实验室设备借用与维修业务工具（供 AI 智能体 Function Calling 调用）
 *
 * 说明：
 * 1. 该类会被 JToolProvider 通过无参构造反射实例化，因此不要使用构造注入，
 *    需要使用 Spring Bean 时统一通过 SpringUtils.getBean(...) 获取；
 * 2. 所有带 @Tool 的方法都会被注册给模型，方法描述与参数描述要写清楚“什么时候用”。
 *
 * 在【AI 工具箱 → 工具】新增 builtin 工具，类名填：
 * com.ruoyi.ai.tool.LabTool
 *
 * @author ruoyi-langchain4j course design
 */
public class LabTool
{
    @Tool("根据设备编号查询实验室设备的名称、状态、位置、型号和保管人。用户询问某台设备现在能不能借、在哪、是否在维修时使用。")
    public String queryDevice(@P("设备编号，例如 DEV-001") String deviceCode)
    {
        if (StringUtils.isBlank(deviceCode))
        {
            return "请提供设备编号，例如 DEV-001";
        }
        ILabDeviceService deviceService = SpringUtils.getBean(ILabDeviceService.class);
        LabDevice device = deviceService.selectLabDeviceByCode(normalizeCode(deviceCode));
        if (device == null)
        {
            return "未找到设备：" + deviceCode;
        }
        return String.format("设备编号：%s；名称：%s；状态：%s；位置：%s；型号：%s；保管人：%s",
                device.getDeviceCode(), device.getDeviceName(), deviceStatusText(device.getStatus()),
                StringUtils.defaultString(device.getLocation(), "未登记"),
                StringUtils.defaultString(device.getModel(), "未登记"),
                StringUtils.defaultString(device.getKeeper(), "未登记"));
    }

    @Tool("按状态查询实验室设备维修工单列表。用户询问待派单、维修中、待验收或已完成的维修工单时使用。")
    public String listRepairOrders(@P("工单状态，取值：0待派单 1维修中 2待验收 3已完成 4已取消；留空表示全部") String status)
    {
        ILabRepairService repairService = SpringUtils.getBean(ILabRepairService.class);
        LabRepair query = new LabRepair();
        if (StringUtils.isNotBlank(status))
        {
            query.setStatus(status.trim());
        }
        List<LabRepair> list = repairService.selectLabRepairList(query);
        if (list.isEmpty())
        {
            return "没有符合条件的维修工单";
        }
        return list.stream().limit(10)
                .map(r -> String.format("%s｜%s %s｜%s｜维修人：%s｜报修人：%s｜故障：%s",
                        r.getRepairNo(), r.getDeviceCode(), r.getDeviceName(),
                        repairStatusText(r.getStatus()),
                        StringUtils.defaultString(r.getAssignee(), "未派单"),
                        StringUtils.defaultString(r.getReporterName(), "未知"),
                        StringUtils.defaultString(r.getFaultDesc(), "")))
                .collect(Collectors.joining("\n"));
    }

    @Tool("根据维修单号查询维修工单详情。用户提供维修单号、想了解故障处理进度时使用。")
    public String queryRepairOrder(@P("维修单号，例如 RP202612010002") String repairNo)
    {
        if (StringUtils.isBlank(repairNo))
        {
            return "请提供维修单号";
        }
        ILabRepairService repairService = SpringUtils.getBean(ILabRepairService.class);
        LabRepair query = new LabRepair();
        query.setRepairNo(normalizeCode(repairNo));
        List<LabRepair> list = repairService.selectLabRepairList(query);
        if (list.isEmpty())
        {
            return "未找到维修工单：" + repairNo;
        }
        LabRepair r = list.get(0);
        return String.format("维修单号：%s；设备：%s %s；故障：%s；等级：%s；状态：%s；维修人：%s；维修结果：%s；报修人：%s",
                r.getRepairNo(), r.getDeviceCode(), r.getDeviceName(),
                StringUtils.defaultString(r.getFaultDesc(), ""),
                faultLevelText(r.getFaultLevel()), repairStatusText(r.getStatus()),
                StringUtils.defaultString(r.getAssignee(), "未派单"),
                StringUtils.defaultString(r.getRepairResult(), "暂无"),
                StringUtils.defaultString(r.getReporterName(), "未知"));
    }

    @Tool("为指定设备创建一条维修工单（报修）。用户明确要求报修、创建维修单且提供了设备编号和故障现象时使用。创建后工单状态为待派单，需要实验室管理员派单。故障等级按故障初判 SOP 传入。")
    public String createRepairOrder(@P("设备编号，例如 DEV-007") String deviceCode,
                                    @P("报修人姓名，例如 学生张三") String reporterName,
                                    @P("故障现象描述") String faultDesc,
                                    @P("故障等级：1一般，2严重，3紧急；根据故障初判 SOP 判断，无法判断时填1") String faultLevel)
    {
        if (StringUtils.isBlank(deviceCode) || StringUtils.isBlank(faultDesc))
        {
            return "创建设备报修失败：设备编号和故障描述不能为空";
        }
        ILabDeviceService deviceService = SpringUtils.getBean(ILabDeviceService.class);
        ILabRepairService repairService = SpringUtils.getBean(ILabRepairService.class);
        LabDevice device = deviceService.selectLabDeviceByCode(normalizeCode(deviceCode));
        if (device == null)
        {
            return "创建设备报修失败：未找到设备 " + deviceCode;
        }
        LabRepair repair = new LabRepair();
        repair.setDeviceId(device.getDeviceId());
        repair.setReporterName(StringUtils.isBlank(reporterName) ? "AI助手代办" : reporterName.trim());
        repair.setFaultDesc(faultDesc.trim());
        repair.setFaultLevel(StringUtils.isBlank(faultLevel) ? "1" : faultLevel.trim());
        repair.setCreateBy("AI助手");
        try
        {
            repairService.insertLabRepair(repair);
        }
        catch (ServiceException e)
        {
            return "创建设备报修失败：" + e.getMessage();
        }
        return String.format("已创建维修工单 %s，设备 %s（%s），当前状态：待派单。请等待实验室管理员派单。",
                repair.getRepairNo(), device.getDeviceCode(), device.getDeviceName());
    }

    @Tool("查询库存低于或等于预警值的实验室耗材列表。用户询问哪些耗材需要补货、库存是否充足时使用。")
    public String listLowStockConsumables()
    {
        ILabConsumableService consumableService = SpringUtils.getBean(ILabConsumableService.class);
        List<LabConsumable> consumables = consumableService.selectLabConsumableList(new LabConsumable());
        List<LabConsumable> lowStock = new ArrayList<>();
        for (LabConsumable consumable : consumables)
        {
            if (consumable.getStock() != null && consumable.getMinStock() != null
                    && consumable.getStock() <= consumable.getMinStock())
            {
                lowStock.add(consumable);
            }
        }
        if (lowStock.isEmpty())
        {
            return "当前没有低于预警值的耗材";
        }
        return lowStock.stream()
                .map(c -> String.format("%s｜%s｜库存：%d %s｜预警值：%d｜位置：%s",
                        c.getConsumableCode(), c.getConsumableName(), c.getStock(), c.getUnit(),
                        c.getMinStock(), StringUtils.defaultString(c.getLocation(), "未登记")))
                .collect(Collectors.joining("\n"));
    }

    @Tool("查询实验室设备借用记录，可按申请人姓名过滤。用户询问某人借了哪些设备、借用是否已归还时使用。")
    public String listBorrowRecords(@P("申请人姓名，可留空查询全部") String applicantName)
    {
        ILabBorrowService borrowService = SpringUtils.getBean(ILabBorrowService.class);
        LabBorrow query = new LabBorrow();
        if (StringUtils.isNotBlank(applicantName))
        {
            query.setApplicantName(applicantName.trim());
        }
        List<LabBorrow> list = borrowService.selectLabBorrowList(query);
        if (list.isEmpty())
        {
            return "没有符合条件的借用记录";
        }
        return list.stream().limit(10)
                .map(b -> String.format("%s｜设备：%s %s｜申请人：%s｜状态：%s｜用途：%s",
                        b.getApplyNo(), b.getDeviceCode(), b.getDeviceName(),
                        StringUtils.defaultString(b.getApplicantName(), "未知"),
                        borrowStatusText(b.getStatus()),
                        StringUtils.defaultString(b.getBorrowReason(), "")))
                .collect(Collectors.joining("\n"));
    }

    @Tool("根据借用申请单号查询借用申请详情。用户询问某个借用申请当前状态、借用人、设备、借用时间或审批意见时使用。")
    public String queryBorrowOrder(@P("借用申请单号，例如 BR202612010002") String applyNo)
    {
        if (StringUtils.isBlank(applyNo))
        {
            return "请提供借用申请单号";
        }
        ILabBorrowService borrowService = SpringUtils.getBean(ILabBorrowService.class);
        LabBorrow query = new LabBorrow();
        String normalizedApplyNo = normalizeCode(applyNo);
        query.setApplyNo(normalizedApplyNo);
        List<LabBorrow> list = borrowService.selectLabBorrowList(query);
        LabBorrow borrow = null;
        for (LabBorrow item : list)
        {
            if (normalizedApplyNo.equals(item.getApplyNo()))
            {
                borrow = item;
                break;
            }
        }
        if (borrow == null)
        {
            return "未找到借用申请：" + applyNo;
        }
        return String.format("申请单号：%s；设备：%s %s；申请人：%s；状态：%s；用途：%s；预计借出：%s；预计归还：%s；审批人：%s；审批意见：%s；实际归还：%s",
                borrow.getApplyNo(), borrow.getDeviceCode(), borrow.getDeviceName(),
                StringUtils.defaultString(borrow.getApplicantName(), "未知"),
                borrowStatusText(borrow.getStatus()),
                StringUtils.defaultString(borrow.getBorrowReason(), ""),
                formatDate(borrow.getStartTime()), formatDate(borrow.getEndTime()),
                StringUtils.defaultString(borrow.getApproveBy(), "未审批"),
                StringUtils.defaultString(borrow.getApproveRemark(), "无"),
                formatDate(borrow.getReturnTime()));
    }

    @Tool("根据耗材编号查询耗材当前库存、最低库存预警值、单位和存放位置。用户询问某个耗材库存是否充足、是否需要补货时使用。")
    public String queryConsumable(@P("耗材编号，例如 CON-002") String consumableCode)
    {
        if (StringUtils.isBlank(consumableCode))
        {
            return "请提供耗材编号，例如 CON-002";
        }
        ILabConsumableService consumableService = SpringUtils.getBean(ILabConsumableService.class);
        LabConsumable consumable = consumableService.selectLabConsumableByCode(normalizeCode(consumableCode));
        if (consumable == null)
        {
            return "未找到耗材：" + consumableCode;
        }
        String warning = "";
        if (consumable.getStock() != null && consumable.getMinStock() != null
                && consumable.getStock() <= consumable.getMinStock())
        {
            warning = "（库存已低于或等于预警值，需要补货）";
        }
        return String.format("耗材编号：%s；名称：%s；当前库存：%d %s%s；最低库存预警值：%d；存放位置：%s",
                consumable.getConsumableCode(), consumable.getConsumableName(),
                consumable.getStock() == null ? 0 : consumable.getStock(),
                StringUtils.defaultString(consumable.getUnit(), ""), warning,
                consumable.getMinStock() == null ? 0 : consumable.getMinStock(),
                StringUtils.defaultString(consumable.getLocation(), "未登记"));
    }

    /**
     * 模型可能把“DEV-001（数字示波器）”或“RP...，设备 DEV-007 ...”整段作为参数传入，
     * 这里只取第一个分隔符之前的编号部分，提高工具调用的容错性。
     */
    private String normalizeCode(String value)
    {
        if (StringUtils.isBlank(value))
        {
            return "";
        }
        String text = value.trim();
        int cut = text.length();
        for (String separator : new String[]{"（", "(", "，", ",", " ", "\t", "\n", "\r"})
        {
            int index = text.indexOf(separator);
            if (index > 0 && index < cut)
            {
                cut = index;
            }
        }
        return text.substring(0, cut).trim();
    }

    private String formatDate(Date date)
    {
        if (date == null)
        {
            return "未设置";
        }
        return new SimpleDateFormat("yyyy-MM-dd HH:mm").format(date);
    }

    private String deviceStatusText(String status)
    {
        if ("0".equals(status))
        {
            return "在库";
        }
        if ("1".equals(status))
        {
            return "借出";
        }
        if ("2".equals(status))
        {
            return "维修中";
        }
        if ("3".equals(status))
        {
            return "报废";
        }
        return StringUtils.defaultString(status, "未知");
    }

    private String borrowStatusText(String status)
    {
        if ("0".equals(status))
        {
            return "待审批";
        }
        if ("1".equals(status))
        {
            return "已批准";
        }
        if ("2".equals(status))
        {
            return "已借出";
        }
        if ("3".equals(status))
        {
            return "已归还";
        }
        if ("4".equals(status))
        {
            return "已驳回";
        }
        if ("5".equals(status))
        {
            return "已取消";
        }
        return StringUtils.defaultString(status, "未知");
    }

    private String repairStatusText(String status)
    {
        if ("0".equals(status))
        {
            return "待派单";
        }
        if ("1".equals(status))
        {
            return "维修中";
        }
        if ("2".equals(status))
        {
            return "待验收";
        }
        if ("3".equals(status))
        {
            return "已完成";
        }
        if ("4".equals(status))
        {
            return "已取消";
        }
        return StringUtils.defaultString(status, "未知");
    }

    private String faultLevelText(String level)
    {
        if ("1".equals(level))
        {
            return "一般";
        }
        if ("2".equals(level))
        {
            return "严重";
        }
        if ("3".equals(level))
        {
            return "紧急";
        }
        return StringUtils.defaultString(level, "未知");
    }
}
