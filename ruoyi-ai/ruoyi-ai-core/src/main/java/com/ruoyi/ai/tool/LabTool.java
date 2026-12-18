package com.ruoyi.ai.tool;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.spring.SpringUtils;
import com.ruoyi.lab.domain.LabBorrow;
import com.ruoyi.lab.domain.LabConsumable;
import com.ruoyi.lab.domain.LabConsumableRecord;
import com.ruoyi.lab.domain.LabDevice;
import com.ruoyi.lab.domain.LabRepair;
import com.ruoyi.lab.service.ILabBorrowService;
import com.ruoyi.lab.service.ILabConsumableService;
import com.ruoyi.lab.service.ILabDeviceService;
import com.ruoyi.lab.service.ILabRepairService;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

/**
 * 实验室设备借用、维修、耗材与概览业务工具。
 *
 * <p>工具本身不保存登录用户；JToolProvider 在发起 AI 请求时捕获当前登录用户，
 * 按 {@link ToolPermission} 过滤工具，并在工具执行线程恢复 Spring Security 上下文。
 * 因此这里的查询范围、归属校验和写操作人字段都来自请求发起时的登录账号，而不是模型或前端参数。</p>
 *
 * <p>需要在【AI 工具箱 → 工具】中保证 LabTool 的类名为 {@code com.ruoyi.ai.tool.LabTool}，
 * 并绑定到“实验室设备助手”智能体。新增 @Tool 方法会自动注册。</p>
 */
public class LabTool
{
    private static final Logger log = LoggerFactory.getLogger(LabTool.class);

    /* ========================= 查询类工具 ========================= */

    @Tool("根据设备编号查询实验室设备的名称、状态、位置、型号和保管人。用户询问某台设备现在能不能借、在哪里、是否在维修时使用。")
    @ToolPermission("lab:device:query")
    public String queryDevice(@P("设备编号，例如 DEV-001") String deviceCode)
    {
        return safe("查询设备失败", () -> {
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
        });
    }

    @Tool("按关键字和状态查询设备列表（最多返回 20 条）。关键字可匹配设备编号、名称、型号、位置或保管人。")
    @ToolPermission("lab:device:list")
    public String listDevices(@P(value = "设备关键字，可留空查询全部", required = false) String keyword,
                              @P(value = "设备状态：0在库 1借出 2维修中 3报废，可留空查询全部", required = false) String status)
    {
        return safe("查询设备列表失败", () -> {
            ILabDeviceService deviceService = SpringUtils.getBean(ILabDeviceService.class);
            LabDevice query = new LabDevice();
            if (StringUtils.isNotBlank(status))
            {
                query.setStatus(status.trim());
            }
            List<LabDevice> devices = deviceService.selectLabDeviceList(query);
            String kw = StringUtils.trimToEmpty(keyword);
            List<LabDevice> filtered = devices.stream()
                    .filter(d -> StringUtils.isBlank(kw) || contains(d.getDeviceCode(), kw)
                            || contains(d.getDeviceName(), kw) || contains(d.getModel(), kw)
                            || contains(d.getLocation(), kw) || contains(d.getKeeper(), kw))
                    .collect(Collectors.toList());
            if (filtered.isEmpty())
            {
                return "没有找到符合条件的设备";
            }
            return filtered.stream().limit(20)
                    .map(d -> String.format("%s｜%s｜状态：%s｜位置：%s｜保管人：%s",
                            d.getDeviceCode(), d.getDeviceName(), deviceStatusText(d.getStatus()),
                            StringUtils.defaultString(d.getLocation(), "未登记"),
                            StringUtils.defaultString(d.getKeeper(), "未登记")))
                    .collect(Collectors.joining("\n"));
        });
    }

    @Tool("按设备编号查询耗材当前库存、最低库存预警值、单位和存放位置。用户询问某个耗材是否库存充足时使用。")
    @ToolPermission("lab:consumable:query")
    public String queryConsumable(@P("耗材编号，例如 CON-002") String consumableCode)
    {
        return safe("查询耗材失败", () -> {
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
            String warning = consumable.getStock() != null && consumable.getMinStock() != null
                    && consumable.getStock() <= consumable.getMinStock() ? "（库存已低于或等于预警值，需要补货）" : "";
            return String.format("耗材编号：%s；名称：%s；当前库存：%d %s%s；最低库存预警值：%d；存放位置：%s",
                    consumable.getConsumableCode(), consumable.getConsumableName(),
                    consumable.getStock() == null ? 0 : consumable.getStock(),
                    StringUtils.defaultString(consumable.getUnit(), ""), warning,
                    consumable.getMinStock() == null ? 0 : consumable.getMinStock(),
                    StringUtils.defaultString(consumable.getLocation(), "未登记"));
        });
    }

    @Tool("按关键字查询耗材库存列表（最多返回 20 条）。关键字可匹配耗材编号、名称、分类、规格或位置。")
    @ToolPermission("lab:consumable:list")
    public String listConsumables(@P(value = "耗材关键字，可留空查询全部", required = false) String keyword)
    {
        return safe("查询耗材列表失败", () -> {
            ILabConsumableService consumableService = SpringUtils.getBean(ILabConsumableService.class);
            List<LabConsumable> consumables = consumableService.selectLabConsumableList(new LabConsumable());
            String kw = StringUtils.trimToEmpty(keyword);
            List<LabConsumable> filtered = consumables.stream()
                    .filter(c -> StringUtils.isBlank(kw) || contains(c.getConsumableCode(), kw)
                            || contains(c.getConsumableName(), kw) || contains(c.getCategory(), kw)
                            || contains(c.getSpec(), kw) || contains(c.getLocation(), kw))
                    .collect(Collectors.toList());
            if (filtered.isEmpty())
            {
                return "没有找到符合条件的耗材";
            }
            return filtered.stream().limit(20)
                    .map(c -> String.format("%s｜%s｜库存：%d %s｜预警值：%d｜位置：%s",
                            c.getConsumableCode(), c.getConsumableName(),
                            c.getStock() == null ? 0 : c.getStock(), StringUtils.defaultString(c.getUnit(), ""),
                            c.getMinStock() == null ? 0 : c.getMinStock(),
                            StringUtils.defaultString(c.getLocation(), "未登记")))
                    .collect(Collectors.joining("\n"));
        });
    }

    @Tool("查询库存低于或等于预警值的耗材列表。用户询问哪些耗材需要补货时使用。")
    @ToolPermission("lab:consumable:list")
    public String listLowStockConsumables()
    {
        return safe("查询低库存耗材失败", () -> {
            ILabConsumableService consumableService = SpringUtils.getBean(ILabConsumableService.class);
            List<LabConsumable> consumables = consumableService.selectLabConsumableList(new LabConsumable());
            List<LabConsumable> lowStock = consumables.stream()
                    .filter(c -> c.getStock() != null && c.getMinStock() != null
                            && c.getStock() <= c.getMinStock())
                    .collect(Collectors.toList());
            if (lowStock.isEmpty())
            {
                return "当前没有低于预警值的耗材";
            }
            return lowStock.stream()
                    .map(c -> String.format("%s｜%s｜库存：%d %s｜预警值：%d｜位置：%s",
                            c.getConsumableCode(), c.getConsumableName(), c.getStock(),
                            StringUtils.defaultString(c.getUnit(), ""), c.getMinStock(),
                            StringUtils.defaultString(c.getLocation(), "未登记")))
                    .collect(Collectors.joining("\n"));
        });
    }

    @Tool("查询耗材出入库记录，可按耗材编号和记录类型过滤，最多返回 20 条。")
    @ToolPermission("lab:consumable:query")
    public String queryConsumableRecords(@P(value = "耗材编号，可留空查询全部", required = false) String consumableCode,
                                        @P(value = "记录类型：1入库 2出库，可留空查询全部", required = false) String recordType)
    {
        return safe("查询耗材出入库记录失败", () -> {
            ILabConsumableService consumableService = SpringUtils.getBean(ILabConsumableService.class);
            LabConsumableRecord query = new LabConsumableRecord();
            if (StringUtils.isNotBlank(consumableCode))
            {
                LabConsumable consumable = consumableService.selectLabConsumableByCode(normalizeCode(consumableCode));
                if (consumable == null)
                {
                    return "未找到耗材：" + consumableCode;
                }
                query.setConsumableId(consumable.getConsumableId());
            }
            if (StringUtils.isNotBlank(recordType))
            {
                query.setRecordType(recordType.trim());
            }
            List<LabConsumableRecord> records = consumableService.selectLabConsumableRecordList(query);
            if (records.isEmpty())
            {
                return "没有符合条件的出入库记录";
            }
            return records.stream().limit(20)
                    .map(r -> String.format("%s｜%s｜数量：%d｜操作人：%s｜时间：%s｜备注：%s",
                            StringUtils.defaultString(r.getConsumableName(), "未知耗材"),
                            "1".equals(r.getRecordType()) ? "入库" : "2".equals(r.getRecordType()) ? "出库" : "未知类型",
                            r.getQuantity() == null ? 0 : r.getQuantity(),
                            StringUtils.defaultString(r.getOperatorName(), "未知"),
                            formatDate(r.getRecordTime()), StringUtils.defaultString(r.getRemark(), "")))
                    .collect(Collectors.joining("\n"));
        });
    }

    @Tool("按申请单号查询借用申请详情，包括设备、申请人、状态、借用事由、时间、审批意见和归还时间。")
    @ToolPermission("lab:borrow:query")
    public String queryBorrowOrder(@P("借用申请单号，例如 BR202612010002") String applyNo)
    {
        return safe("查询借用申请失败", () -> {
            if (StringUtils.isBlank(applyNo))
            {
                return "请提供借用申请单号";
            }
            ILabBorrowService borrowService = SpringUtils.getBean(ILabBorrowService.class);
            LabBorrow borrow = resolveBorrow(borrowService, applyNo);
            if (borrow == null)
            {
                return "未找到借用申请：" + applyNo;
            }
            if (!canViewBorrow(borrow))
            {
                return "无权查看该借用申请";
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
        });
    }

    @Tool("查询借用记录，可按申请人姓名过滤，最多返回 10 条。申请人只能看到自己的记录，管理员/实验室管理员可查看全部。")
    @ToolPermission("lab:borrow:list")
    public String listBorrowRecords(@P(value = "申请人姓名，可留空查询全部", required = false) String applicantName)
    {
        return safe("查询借用记录失败", () -> {
            ILabBorrowService borrowService = SpringUtils.getBean(ILabBorrowService.class);
            LabBorrow query = new LabBorrow();
            if (StringUtils.isNotBlank(applicantName))
            {
                query.setApplicantName(applicantName.trim());
            }
            applyBorrowScope(query);
            List<LabBorrow> list = borrowService.selectLabBorrowList(query);
            if (list.isEmpty())
            {
                return "没有符合条件的借用记录";
            }
            return list.stream().limit(10)
                    .map(b -> String.format("%s（ID:%s）｜设备：%s %s｜申请人：%s｜状态：%s｜用途：%s",
                            b.getApplyNo(), b.getBorrowId(), b.getDeviceCode(), b.getDeviceName(),
                            StringUtils.defaultString(b.getApplicantName(), "未知"),
                            borrowStatusText(b.getStatus()),
                            StringUtils.defaultString(b.getBorrowReason(), "")))
                    .collect(Collectors.joining("\n"));
        });
    }

    @Tool("查询已借出且超过预计归还时间仍未归还的逾期借用记录，最多返回 10 条；只返回当前登录账号数据范围内的记录。")
    @ToolPermission("lab:borrow:list")
    public String listOverdueBorrows()
    {
        return safe("查询逾期借用记录失败", () -> {
            ILabBorrowService borrowService = SpringUtils.getBean(ILabBorrowService.class);
            LabBorrow query = new LabBorrow();
            applyBorrowScope(query);
            List<LabBorrow> list = borrowService.selectOverdueBorrowList(query);
            if (list.isEmpty())
            {
                return "当前没有逾期未归还的借用记录";
            }
            Date now = new Date();
            long oneDay = 24L * 60 * 60 * 1000;
            return list.stream().limit(10)
                    .map(b -> {
                        long overdueDays = b.getEndTime() == null ? 0
                                : Math.max(1L, (now.getTime() - b.getEndTime().getTime() + oneDay - 1) / oneDay);
                        return String.format("%s（ID:%s）｜设备：%s %s｜申请人：%s｜状态：%s｜预计归还：%s｜已逾期约 %d 天",
                                b.getApplyNo(), b.getBorrowId(), b.getDeviceCode(), b.getDeviceName(),
                                StringUtils.defaultString(b.getApplicantName(), "未知"),
                                borrowStatusText(b.getStatus()), formatDate(b.getEndTime()), overdueDays);
                    })
                    .collect(Collectors.joining("\n"));
        });
    }

    @Tool("按维修单号查询维修工单详情，包括设备、故障描述、故障等级、状态、维修人、维修结果、报修人和验收信息。")
    @ToolPermission("lab:repair:query")
    public String queryRepairOrder(@P("维修单号，例如 RP202612010002") String repairNo)
    {
        return safe("查询维修工单失败", () -> {
            if (StringUtils.isBlank(repairNo))
            {
                return "请提供维修单号";
            }
            ILabRepairService repairService = SpringUtils.getBean(ILabRepairService.class);
            LabRepair repair = resolveRepair(repairService, repairNo);
            if (repair == null)
            {
                return "未找到维修工单：" + repairNo;
            }
            if (!canViewRepair(repair))
            {
                return "无权查看该维修工单";
            }
            return String.format("维修单号：%s（ID:%s）；设备：%s %s；故障：%s；等级：%s；状态：%s；维修人：%s；维修结果：%s；报修人：%s；验收意见：%s",
                    repair.getRepairNo(), repair.getRepairId(), repair.getDeviceCode(), repair.getDeviceName(),
                    StringUtils.defaultString(repair.getFaultDesc(), ""),
                    faultLevelText(repair.getFaultLevel()), repairStatusText(repair.getStatus()),
                    StringUtils.defaultString(repair.getAssignee(), "未派单"),
                    StringUtils.defaultString(repair.getRepairResult(), "暂无"),
                    StringUtils.defaultString(repair.getReporterName(), "未知"),
                    StringUtils.defaultString(repair.getAcceptRemark(), ""));
        });
    }

    @Tool("按状态查询维修工单列表，最多返回 10 条。维修员只能看到派给自己的工单，申请人只能看到自己提交的工单，管理员/实验室管理员可查看全部。")
    @ToolPermission("lab:repair:list")
    public String listRepairOrders(@P(value = "工单状态，取值：0待派单 1维修中 2待验收 3已完成 4已取消；留空表示全部", required = false) String status)
    {
        return safe("查询维修工单列表失败", () -> {
            ILabRepairService repairService = SpringUtils.getBean(ILabRepairService.class);
            LabRepair query = new LabRepair();
            if (StringUtils.isNotBlank(status))
            {
                query.setStatus(status.trim());
            }
            applyRepairScope(query);
            List<LabRepair> list = repairService.selectLabRepairList(query);
            if (list.isEmpty())
            {
                return "没有符合条件的维修工单";
            }
            return list.stream().limit(10)
                    .map(r -> String.format("%s（ID:%s）｜%s %s｜%s｜维修人：%s｜报修人：%s｜故障：%s",
                            r.getRepairNo(), r.getRepairId(), r.getDeviceCode(), r.getDeviceName(),
                            repairStatusText(r.getStatus()),
                            StringUtils.defaultString(r.getAssignee(), "未派单"),
                            StringUtils.defaultString(r.getReporterName(), "未知"),
                            StringUtils.defaultString(r.getFaultDesc(), "")))
                    .collect(Collectors.joining("\n"));
        });
    }

    @Tool("查询实验室概览统计：设备状态分布、借用和维修待处理数量、低库存耗材数量。统计范围与当前登录账号的数据权限一致。")
    @ToolPermission("lab:dashboard:list")
    public String getDashboardStats()
    {
        return safe("查询实验室概览失败", () -> {
            ILabDeviceService deviceService = SpringUtils.getBean(ILabDeviceService.class);
            ILabBorrowService borrowService = SpringUtils.getBean(ILabBorrowService.class);
            ILabRepairService repairService = SpringUtils.getBean(ILabRepairService.class);
            ILabConsumableService consumableService = SpringUtils.getBean(ILabConsumableService.class);

            List<LabDevice> devices = deviceService.selectLabDeviceList(new LabDevice());
            Map<String, Integer> deviceStatus = new LinkedHashMap<>();
            for (LabDevice device : devices)
            {
                deviceStatus.merge(StringUtils.defaultString(device.getStatus(), "unknown"), 1, Integer::sum);
            }

            LabBorrow borrowQuery = new LabBorrow();
            LabRepair repairQuery = new LabRepair();
            applyBorrowScope(borrowQuery);
            applyRepairScope(repairQuery);
            List<LabBorrow> borrows = borrowService.selectLabBorrowList(borrowQuery);
            List<LabRepair> repairs = repairService.selectLabRepairList(repairQuery);

            long pendingBorrow = borrows.stream().filter(b -> "0".equals(b.getStatus())).count();
            long pendingRepair = repairs.stream().filter(r -> "0".equals(r.getStatus())).count();
            long waitingAccept = repairs.stream().filter(r -> "2".equals(r.getStatus())).count();

            List<LabConsumable> consumables = consumableService.selectLabConsumableList(new LabConsumable());
            long lowStock = consumables.stream()
                    .filter(c -> c.getStock() != null && c.getMinStock() != null
                            && c.getStock() <= c.getMinStock())
                    .count();

            return String.format("设备总数：%d（在库 %d、借出 %d、维修中 %d、报废 %d）；借用：待审批 %d；维修：待派单 %d、待验收 %d；低库存耗材：%d 种",
                    devices.size(),
                    deviceStatus.getOrDefault("0", 0), deviceStatus.getOrDefault("1", 0),
                    deviceStatus.getOrDefault("2", 0), deviceStatus.getOrDefault("3", 0),
                    pendingBorrow, pendingRepair, waitingAccept, lowStock);
        });
    }

    /* ========================= 借用写操作 ========================= */

    @Tool("为当前登录账号提交一条设备借用申请。申请人和申请时间由系统自动使用当前账号，不能替他人申请。需要设备编号、借用事由，可选预计借出/归还时间。")
    @ToolPermission("lab:borrow:add")
    public String createBorrowOrder(@P("设备编号，例如 DEV-004") String deviceCode,
                                    @P("借用事由，必须具体") String borrowReason,
                                    @P(value = "预计借出时间，格式 yyyy-MM-dd HH:mm:ss，可留空", required = false) String startTime,
                                    @P(value = "预计归还时间，格式 yyyy-MM-dd HH:mm:ss，可留空", required = false) String endTime)
    {
        return safe("创建借用申请失败", () -> {
            if (StringUtils.isBlank(deviceCode) || StringUtils.isBlank(borrowReason))
            {
                throw new ServiceException("设备编号和借用事由不能为空");
            }
            ILabDeviceService deviceService = SpringUtils.getBean(ILabDeviceService.class);
            ILabBorrowService borrowService = SpringUtils.getBean(ILabBorrowService.class);
            LabDevice device = deviceService.selectLabDeviceByCode(normalizeCode(deviceCode));
            if (device == null)
            {
                throw new ServiceException("未找到设备：" + deviceCode);
            }
            LoginUser loginUser = SecurityUtils.getLoginUser();
            LabBorrow borrow = new LabBorrow();
            borrow.setDeviceId(device.getDeviceId());
            borrow.setBorrowReason(borrowReason.trim());
            borrow.setStartTime(parseDate(startTime, "预计借出时间"));
            borrow.setEndTime(parseDate(endTime, "预计归还时间"));
            borrow.setApplicantId(loginUser.getUserId());
            borrow.setApplicantName(nickname(loginUser));
            borrow.setCreateBy(SecurityUtils.getUsername());
            borrowService.insertLabBorrow(borrow);
            return String.format("已创建借用申请 %s，设备：%s %s，申请人：%s，当前状态：待审批。",
                    borrow.getApplyNo(), device.getDeviceCode(), device.getDeviceName(), borrow.getApplicantName());
        });
    }

    @Tool("修改待审批的借用申请，只能修改设备、借用事由和预计借出/归还时间；设备编号、事由、时间留空表示保持不变。")
    @ToolPermission("lab:borrow:edit")
    public String updateBorrowOrder(@P("借用申请单号，例如 BR202612010002") String applyNo,
                                    @P(value = "新的设备编号，可留空不变", required = false) String deviceCode,
                                    @P(value = "新的借用事由，可留空不变", required = false) String borrowReason,
                                    @P(value = "新的预计借出时间 yyyy-MM-dd HH:mm:ss，可留空不变", required = false) String startTime,
                                    @P(value = "新的预计归还时间 yyyy-MM-dd HH:mm:ss，可留空不变", required = false) String endTime)
    {
        return safe("修改借用申请失败", () -> {
            ILabBorrowService borrowService = SpringUtils.getBean(ILabBorrowService.class);
            ILabDeviceService deviceService = SpringUtils.getBean(ILabDeviceService.class);
            LabBorrow old = resolveBorrow(borrowService, applyNo);
            if (old == null)
            {
                throw new ServiceException("未找到借用申请：" + applyNo);
            }
            LabBorrow update = new LabBorrow();
            update.setBorrowId(old.getBorrowId());
            if (StringUtils.isNotBlank(deviceCode))
            {
                LabDevice device = deviceService.selectLabDeviceByCode(normalizeCode(deviceCode));
                if (device == null)
                {
                    throw new ServiceException("未找到设备：" + deviceCode);
                }
                update.setDeviceId(device.getDeviceId());
            }
            if (StringUtils.isNotBlank(borrowReason))
            {
                update.setBorrowReason(borrowReason.trim());
            }
            Date start = parseDate(startTime, "预计借出时间");
            Date end = parseDate(endTime, "预计归还时间");
            if (start != null)
            {
                update.setStartTime(start);
            }
            if (end != null)
            {
                update.setEndTime(end);
            }
            update.setUpdateBy(SecurityUtils.getUsername());
            borrowService.updateLabBorrow(update);
            return "借用申请 " + old.getApplyNo() + " 已更新。";
        });
    }

    @Tool("删除一条借用申请（只有待审批、已归还、已驳回或已取消的申请可以删除；需要借用删除权限，删除前务必确认申请单号）。")
    @ToolPermission("lab:borrow:remove")
    public String deleteBorrowOrder(@P("借用申请单号") String applyNo)
    {
        return safe("删除借用申请失败", () -> {
            ILabBorrowService borrowService = SpringUtils.getBean(ILabBorrowService.class);
            LabBorrow borrow = resolveBorrow(borrowService, applyNo);
            if (borrow == null)
            {
                throw new ServiceException("未找到借用申请：" + applyNo);
            }
            borrowService.deleteLabBorrowById(borrow.getBorrowId());
            return "借用申请 " + borrow.getApplyNo() + " 已删除。";
        });
    }

    @Tool("审批待审批的借用申请。approved 为 true 表示通过，false 表示驳回，可填写审批意见。")
    @ToolPermission("lab:borrow:approve")
    public String approveBorrowOrder(@P("借用申请单号") String applyNo,
                                     @P("是否通过：true 通过，false 驳回") boolean approved,
                                     @P(value = "审批意见，可留空", required = false) String approveRemark)
    {
        return safe("审批借用申请失败", () -> {
            ILabBorrowService borrowService = SpringUtils.getBean(ILabBorrowService.class);
            LabBorrow borrow = resolveBorrow(borrowService, applyNo);
            if (borrow == null)
            {
                throw new ServiceException("未找到借用申请：" + applyNo);
            }
            borrowService.approveLabBorrow(borrow.getBorrowId(), approved, approveRemark,
                    SecurityUtils.getUsername());
            return "借用申请 " + borrow.getApplyNo() + " 已" + (approved ? "审批通过" : "驳回") + "。";
        });
    }

    @Tool("办理借用借出：把已批准的借用申请变成已借出，并同步设备状态为借出。")
    @ToolPermission("lab:borrow:issue")
    public String issueBorrowOrder(@P("借用申请单号") String applyNo)
    {
        return safe("办理借出失败", () -> {
            ILabBorrowService borrowService = SpringUtils.getBean(ILabBorrowService.class);
            LabBorrow borrow = resolveBorrow(borrowService, applyNo);
            if (borrow == null)
            {
                throw new ServiceException("未找到借用申请：" + applyNo);
            }
            borrowService.issueLabBorrow(borrow.getBorrowId(), SecurityUtils.getUsername());
            return "借用申请 " + borrow.getApplyNo() + " 已办理借出，设备 " + borrow.getDeviceCode() + " 状态已变为借出。";
        });
    }

    @Tool("登记归还：把已借出的申请变成已归还，并同步设备状态为在库。只能归还自己的申请，管理员/实验室管理员可代为归还。")
    @ToolPermission("lab:borrow:return")
    public String returnBorrowOrder(@P("借用申请单号") String applyNo)
    {
        return safe("登记归还失败", () -> {
            ILabBorrowService borrowService = SpringUtils.getBean(ILabBorrowService.class);
            LabBorrow borrow = resolveBorrow(borrowService, applyNo);
            if (borrow == null)
            {
                throw new ServiceException("未找到借用申请：" + applyNo);
            }
            if (!canManageBorrow(borrow))
            {
                throw new ServiceException("只能归还自己的借用申请");
            }
            borrowService.returnLabBorrow(borrow.getBorrowId(), SecurityUtils.getUsername());
            return "借用申请 " + borrow.getApplyNo() + " 已归还，设备 " + borrow.getDeviceCode() + " 状态恢复在库。";
        });
    }

    @Tool("取消待审批的借用申请。只能取消自己的申请，管理员/实验室管理员可代为取消。")
    @ToolPermission("lab:borrow:cancel")
    public String cancelBorrowOrder(@P("借用申请单号") String applyNo)
    {
        return safe("取消借用申请失败", () -> {
            ILabBorrowService borrowService = SpringUtils.getBean(ILabBorrowService.class);
            LabBorrow borrow = resolveBorrow(borrowService, applyNo);
            if (borrow == null)
            {
                throw new ServiceException("未找到借用申请：" + applyNo);
            }
            if (!canManageBorrow(borrow))
            {
                throw new ServiceException("只能取消自己的借用申请");
            }
            borrowService.cancelLabBorrow(borrow.getBorrowId(), SecurityUtils.getUsername());
            return "借用申请 " + borrow.getApplyNo() + " 已取消。";
        });
    }

    /* ========================= 维修写操作 ========================= */

    @Tool("为当前登录账号创建维修工单（报修）。报修人自动为当前账号，不能替他人报修。需要设备编号、故障现象描述和故障等级（1一般、2严重、3紧急）。")
    @ToolPermission("lab:repair:add")
    public String createRepairOrder(@P("设备编号，例如 DEV-007") String deviceCode,
                                    @P("故障现象描述") String faultDesc,
                                    @P(value = "故障等级：1一般 2严重 3紧急；按 SOP 判断，无法判断时可填 1", required = false) String faultLevel)
    {
        return safe("创建设备报修失败", () -> {
            if (StringUtils.isBlank(deviceCode) || StringUtils.isBlank(faultDesc))
            {
                throw new ServiceException("设备编号和故障描述不能为空");
            }
            ILabDeviceService deviceService = SpringUtils.getBean(ILabDeviceService.class);
            ILabRepairService repairService = SpringUtils.getBean(ILabRepairService.class);
            LabDevice device = deviceService.selectLabDeviceByCode(normalizeCode(deviceCode));
            if (device == null)
            {
                throw new ServiceException("未找到设备：" + deviceCode);
            }
            LoginUser loginUser = SecurityUtils.getLoginUser();
            LabRepair repair = new LabRepair();
            repair.setDeviceId(device.getDeviceId());
            repair.setReporterId(loginUser.getUserId());
            repair.setReporterName(nickname(loginUser));
            repair.setFaultDesc(faultDesc.trim());
            repair.setFaultLevel(StringUtils.isBlank(faultLevel) ? "1" : faultLevel.trim());
            repair.setCreateBy(SecurityUtils.getUsername());
            repairService.insertLabRepair(repair);
            return String.format("已创建维修工单 %s，设备 %s（%s），报修人：%s，故障等级：%s，当前状态：待派单。",
                    repair.getRepairNo(), device.getDeviceCode(), device.getDeviceName(),
                    repair.getReporterName(), faultLevelText(repair.getFaultLevel()));
        });
    }

    @Tool("修改待派单维修工单的设备、故障描述或故障等级；设备编号、故障描述、故障等级留空表示保持不变。")
    @ToolPermission("lab:repair:edit")
    public String updateRepairOrder(@P("维修单号") String repairNo,
                                    @P(value = "新的设备编号，可留空不变", required = false) String deviceCode,
                                    @P(value = "新的故障描述，可留空不变", required = false) String faultDesc,
                                    @P(value = "新的故障等级 1一般/2严重/3紧急，可留空不变", required = false) String faultLevel)
    {
        return safe("修改维修工单失败", () -> {
            ILabRepairService repairService = SpringUtils.getBean(ILabRepairService.class);
            ILabDeviceService deviceService = SpringUtils.getBean(ILabDeviceService.class);
            LabRepair old = resolveRepair(repairService, repairNo);
            if (old == null)
            {
                throw new ServiceException("未找到维修工单：" + repairNo);
            }
            LabRepair update = new LabRepair();
            update.setRepairId(old.getRepairId());
            if (StringUtils.isNotBlank(deviceCode))
            {
                LabDevice device = deviceService.selectLabDeviceByCode(normalizeCode(deviceCode));
                if (device == null)
                {
                    throw new ServiceException("未找到设备：" + deviceCode);
                }
                update.setDeviceId(device.getDeviceId());
            }
            if (StringUtils.isNotBlank(faultDesc))
            {
                update.setFaultDesc(faultDesc.trim());
            }
            if (StringUtils.isNotBlank(faultLevel))
            {
                update.setFaultLevel(faultLevel.trim());
            }
            update.setUpdateBy(SecurityUtils.getUsername());
            repairService.updateLabRepair(update);
            return "维修工单 " + old.getRepairNo() + " 已更新。";
        });
    }

    @Tool("删除一条维修工单（只有待派单、已完成或已取消的工单可以删除；需要维修删除权限，删除前务必确认维修单号）。")
    @ToolPermission("lab:repair:remove")
    public String deleteRepairOrder(@P("维修单号") String repairNo)
    {
        return safe("删除维修工单失败", () -> {
            ILabRepairService repairService = SpringUtils.getBean(ILabRepairService.class);
            LabRepair repair = resolveRepair(repairService, repairNo);
            if (repair == null)
            {
                throw new ServiceException("未找到维修工单：" + repairNo);
            }
            repairService.deleteLabRepairById(repair.getRepairId());
            return "维修工单 " + repair.getRepairNo() + " 已删除。";
        });
    }

    @Tool("派单：把待派单的维修工单指派给维修人账号，工单进入维修中，设备进入维修中。")
    @ToolPermission("lab:repair:assign")
    public String assignRepairOrder(@P("维修单号，例如 RP202612010002") String repairNo,
                                    @P("维修人账号，例如 lab_repair") String assignee)
    {
        return safe("派单失败", () -> {
            if (StringUtils.isBlank(assignee))
            {
                throw new ServiceException("请提供维修人账号");
            }
            ILabRepairService repairService = SpringUtils.getBean(ILabRepairService.class);
            LabRepair repair = resolveRepair(repairService, repairNo);
            if (repair == null)
            {
                throw new ServiceException("未找到维修工单：" + repairNo);
            }
            repairService.assignLabRepair(repair.getRepairId(), assignee.trim(), SecurityUtils.getUsername());
            return "维修工单 " + repair.getRepairNo() + " 已派给 " + assignee.trim() + "，当前状态：维修中。";
        });
    }

    @Tool("提交维修结果：维修中工单变为待验收。只能处理派给自己的工单，管理员/实验室管理员可代为处理。")
    @ToolPermission("lab:repair:finish")
    public String finishRepairOrder(@P("维修单号") String repairNo,
                                    @P("维修结果说明") String repairResult)
    {
        return safe("完成维修失败", () -> {
            if (StringUtils.isBlank(repairResult))
            {
                throw new ServiceException("维修结果不能为空");
            }
            ILabRepairService repairService = SpringUtils.getBean(ILabRepairService.class);
            LabRepair repair = resolveRepair(repairService, repairNo);
            if (repair == null)
            {
                throw new ServiceException("未找到维修工单：" + repairNo);
            }
            if (!canFinishRepair(repair))
            {
                throw new ServiceException("只能处理派给自己的维修工单");
            }
            repairService.finishLabRepair(repair.getRepairId(), repairResult.trim(), SecurityUtils.getUsername());
            return "维修工单 " + repair.getRepairNo() + " 已提交维修结果，当前状态：待验收。";
        });
    }

    @Tool("验收维修工单：待验收工单可通过或退回。accepted=true 表示通过并完成，false 表示不通过并退回维修中。只能验收自己提交的工单，管理员/实验室管理员可代为验收。")
    @ToolPermission("lab:repair:accept")
    public String acceptRepairOrder(@P("维修单号") String repairNo,
                                    @P("是否通过：true 通过，false 不通过") boolean accepted,
                                    @P(value = "验收意见，可留空", required = false) String acceptRemark)
    {
        return safe("验收维修工单失败", () -> {
            ILabRepairService repairService = SpringUtils.getBean(ILabRepairService.class);
            LabRepair repair = resolveRepair(repairService, repairNo);
            if (repair == null)
            {
                throw new ServiceException("未找到维修工单：" + repairNo);
            }
            if (!canAcceptRepair(repair))
            {
                throw new ServiceException("只能验收自己提交的维修工单");
            }
            repairService.acceptLabRepair(repair.getRepairId(), accepted, acceptRemark,
                    SecurityUtils.getUsername());
            return "维修工单 " + repair.getRepairNo() + " 验收" + (accepted ? "通过，工单已完成" : "不通过，工单已退回维修中") + "。";
        });
    }

    @Tool("取消待派单的维修工单。只能取消自己提交的工单，管理员/实验室管理员可代为取消。")
    @ToolPermission("lab:repair:cancel")
    public String cancelRepairOrder(@P("维修单号") String repairNo)
    {
        return safe("取消维修工单失败", () -> {
            ILabRepairService repairService = SpringUtils.getBean(ILabRepairService.class);
            LabRepair repair = resolveRepair(repairService, repairNo);
            if (repair == null)
            {
                throw new ServiceException("未找到维修工单：" + repairNo);
            }
            if (!canAcceptRepair(repair))
            {
                throw new ServiceException("只能取消自己提交的维修工单");
            }
            repairService.cancelLabRepair(repair.getRepairId(), SecurityUtils.getUsername());
            return "维修工单 " + repair.getRepairNo() + " 已取消。";
        });
    }

    /* ========================= 设备台账写操作 ========================= */

    @Tool("新增设备台账。需要设备编号和设备名称，其余字段可留空；新增后默认状态为在库、设备类型为仪器仪表（0）。")
    @ToolPermission("lab:device:add")
    public String createDevice(@P("设备编号，必填，例如 DEV-011") String deviceCode,
                               @P("设备名称，必填") String deviceName,
                               @P(value = "设备类型：0仪器仪表 1通用设备 2其他，可留空", required = false) String deviceType,
                               @P(value = "型号，可留空", required = false) String model,
                               @P(value = "规格参数，可留空", required = false) String spec,
                               @P(value = "存放位置，可留空", required = false) String location,
                               @P(value = "保管人，可留空", required = false) String keeper,
                               @P(value = "购入日期 yyyy-MM-dd，可留空", required = false) String purchaseDate)
    {
        return safe("新增设备失败", () -> {
            ILabDeviceService deviceService = SpringUtils.getBean(ILabDeviceService.class);
            LabDevice device = new LabDevice();
            device.setDeviceCode(StringUtils.trim(deviceCode));
            device.setDeviceName(StringUtils.trim(deviceName));
            device.setDeviceType(StringUtils.trim(deviceType));
            device.setModel(StringUtils.trim(model));
            device.setSpec(StringUtils.trim(spec));
            device.setLocation(StringUtils.trim(location));
            device.setKeeper(StringUtils.trim(keeper));
            Date purchase = parseDate(purchaseDate, "购入日期");
            if (purchase != null)
            {
                device.setPurchaseDate(purchase);
            }
            device.setCreateBy(SecurityUtils.getUsername());
            deviceService.insertLabDevice(device);
            return "已新增设备 " + device.getDeviceCode() + "（" + device.getDeviceName() + "）。";
        });
    }

    @Tool("修改设备台账。以现有设备编号定位，可修改编号、名称、类型、型号、规格、位置、保管人、状态和购入日期；留空的字段保持不变。")
    @ToolPermission("lab:device:edit")
    public String updateDevice(@P("现有设备编号") String deviceCode,
                               @P(value = "新的设备编号，可留空不变", required = false) String newDeviceCode,
                               @P(value = "设备名称，可留空不变", required = false) String deviceName,
                               @P(value = "设备类型 0仪器仪表/1通用设备/2其他，可留空不变", required = false) String deviceType,
                               @P(value = "型号，可留空不变", required = false) String model,
                               @P(value = "规格参数，可留空不变", required = false) String spec,
                               @P(value = "存放位置，可留空不变", required = false) String location,
                               @P(value = "保管人，可留空不变", required = false) String keeper,
                               @P(value = "状态：0在库 1借出 2维修中 3报废，可留空不变", required = false) String status,
                               @P(value = "购入日期 yyyy-MM-dd，可留空不变", required = false) String purchaseDate)
    {
        return safe("修改设备失败", () -> {
            ILabDeviceService deviceService = SpringUtils.getBean(ILabDeviceService.class);
            LabDevice old = deviceService.selectLabDeviceByCode(normalizeCode(deviceCode));
            if (old == null)
            {
                throw new ServiceException("未找到设备：" + deviceCode);
            }
            LabDevice update = new LabDevice();
            update.setDeviceId(old.getDeviceId());
            if (StringUtils.isNotBlank(newDeviceCode))
            {
                update.setDeviceCode(newDeviceCode.trim());
            }
            if (StringUtils.isNotBlank(deviceName))
            {
                update.setDeviceName(deviceName.trim());
            }
            if (StringUtils.isNotBlank(deviceType))
            {
                update.setDeviceType(deviceType.trim());
            }
            if (StringUtils.isNotBlank(model))
            {
                update.setModel(model.trim());
            }
            if (StringUtils.isNotBlank(spec))
            {
                update.setSpec(spec.trim());
            }
            if (StringUtils.isNotBlank(location))
            {
                update.setLocation(location.trim());
            }
            if (StringUtils.isNotBlank(keeper))
            {
                update.setKeeper(keeper.trim());
            }
            if (StringUtils.isNotBlank(status))
            {
                update.setStatus(status.trim());
            }
            Date purchase = parseDate(purchaseDate, "购入日期");
            if (purchase != null)
            {
                update.setPurchaseDate(purchase);
            }
            update.setUpdateBy(SecurityUtils.getUsername());
            deviceService.updateLabDevice(update);
            return "设备 " + old.getDeviceCode() + " 已更新。";
        });
    }

    @Tool("删除设备台账（需要设备删除权限，删除前务必确认设备编号）。")
    @ToolPermission("lab:device:remove")
    public String deleteDevice(@P("设备编号") String deviceCode)
    {
        return safe("删除设备失败", () -> {
            ILabDeviceService deviceService = SpringUtils.getBean(ILabDeviceService.class);
            LabDevice device = deviceService.selectLabDeviceByCode(normalizeCode(deviceCode));
            if (device == null)
            {
                throw new ServiceException("未找到设备：" + deviceCode);
            }
            deviceService.deleteLabDeviceById(device.getDeviceId());
            return "设备 " + device.getDeviceCode() + " 已删除。";
        });
    }

    /* ========================= 耗材写操作 ========================= */

    @Tool("新增耗材台账。需要耗材编号和名称，库存、最低库存预警值、分类、规格、单位、位置可留空；初始库存大于 0 时会自动生成一条入库记录。")
    @ToolPermission("lab:consumable:add")
    public String createConsumable(@P("耗材编号，必填，例如 CON-006") String consumableCode,
                                   @P("耗材名称，必填") String consumableName,
                                   @P(value = "耗材分类，可留空", required = false) String category,
                                   @P(value = "规格，可留空", required = false) String spec,
                                   @P(value = "单位，可留空，默认个", required = false) String unit,
                                   @P(value = "初始库存，可留空默认0", required = false) Integer stock,
                                   @P(value = "最低库存预警值，可留空默认0", required = false) Integer minStock,
                                   @P(value = "存放位置，可留空", required = false) String location)
    {
        return safe("新增耗材失败", () -> {
            ILabConsumableService consumableService = SpringUtils.getBean(ILabConsumableService.class);
            LabConsumable consumable = new LabConsumable();
            consumable.setConsumableCode(StringUtils.trim(consumableCode));
            consumable.setConsumableName(StringUtils.trim(consumableName));
            consumable.setCategory(StringUtils.trim(category));
            consumable.setSpec(StringUtils.trim(spec));
            consumable.setUnit(StringUtils.trim(unit));
            consumable.setStock(stock == null ? 0 : stock);
            consumable.setMinStock(minStock == null ? 0 : minStock);
            consumable.setLocation(StringUtils.trim(location));
            consumable.setCreateBy(SecurityUtils.getUsername());
            consumableService.insertLabConsumable(consumable);
            return "已新增耗材 " + consumable.getConsumableCode() + "（" + consumable.getConsumableName() + "）。";
        });
    }

    @Tool("修改耗材台账。以现有耗材编号定位，可修改编号、名称、分类、规格、单位、最低库存预警值和存放位置；留空的字段保持不变。库存只能通过入库/出库工具变更。")
    @ToolPermission("lab:consumable:edit")
    public String updateConsumable(@P("现有耗材编号") String consumableCode,
                                   @P(value = "新的耗材编号，可留空不变", required = false) String newConsumableCode,
                                   @P(value = "耗材名称，可留空不变", required = false) String consumableName,
                                   @P(value = "耗材分类，可留空不变", required = false) String category,
                                   @P(value = "规格，可留空不变", required = false) String spec,
                                   @P(value = "单位，可留空不变", required = false) String unit,
                                   @P(value = "最低库存预警值，可留空不变", required = false) Integer minStock,
                                   @P(value = "存放位置，可留空不变", required = false) String location)
    {
        return safe("修改耗材失败", () -> {
            ILabConsumableService consumableService = SpringUtils.getBean(ILabConsumableService.class);
            LabConsumable old = consumableService.selectLabConsumableByCode(normalizeCode(consumableCode));
            if (old == null)
            {
                throw new ServiceException("未找到耗材：" + consumableCode);
            }
            LabConsumable update = new LabConsumable();
            update.setConsumableId(old.getConsumableId());
            if (StringUtils.isNotBlank(newConsumableCode))
            {
                update.setConsumableCode(newConsumableCode.trim());
            }
            if (StringUtils.isNotBlank(consumableName))
            {
                update.setConsumableName(consumableName.trim());
            }
            if (StringUtils.isNotBlank(category))
            {
                update.setCategory(category.trim());
            }
            if (StringUtils.isNotBlank(spec))
            {
                update.setSpec(spec.trim());
            }
            if (StringUtils.isNotBlank(unit))
            {
                update.setUnit(unit.trim());
            }
            if (minStock != null)
            {
                update.setMinStock(minStock);
            }
            if (StringUtils.isNotBlank(location))
            {
                update.setLocation(location.trim());
            }
            update.setUpdateBy(SecurityUtils.getUsername());
            consumableService.updateLabConsumable(update);
            return "耗材 " + old.getConsumableCode() + " 已更新。";
        });
    }

    @Tool("删除耗材（需要耗材删除权限，会同时删除该耗材的出入库记录；删除前务必确认耗材编号）。")
    @ToolPermission("lab:consumable:remove")
    public String deleteConsumable(@P("耗材编号") String consumableCode)
    {
        return safe("删除耗材失败", () -> {
            ILabConsumableService consumableService = SpringUtils.getBean(ILabConsumableService.class);
            LabConsumable consumable = consumableService.selectLabConsumableByCode(normalizeCode(consumableCode));
            if (consumable == null)
            {
                throw new ServiceException("未找到耗材：" + consumableCode);
            }
            consumableService.deleteLabConsumableById(consumable.getConsumableId());
            return "耗材 " + consumable.getConsumableCode() + " 已删除。";
        });
    }

    @Tool("耗材入库：增加库存并写入入库记录。需要耗材编号和数量，备注可留空。")
    @ToolPermission("lab:consumable:in")
    public String stockInConsumable(@P("耗材编号") String consumableCode,
                                    @P("入库数量，必须大于0") Integer quantity,
                                    @P(value = "备注，可留空", required = false) String remark)
    {
        return safe("耗材入库失败", () -> {
            ILabConsumableService consumableService = SpringUtils.getBean(ILabConsumableService.class);
            LabConsumable consumable = consumableService.selectLabConsumableByCode(normalizeCode(consumableCode));
            if (consumable == null)
            {
                throw new ServiceException("未找到耗材：" + consumableCode);
            }
            consumableService.stockIn(consumable.getConsumableId(), quantity, remark, SecurityUtils.getUsername());
            LabConsumable latest = consumableService.selectLabConsumableById(consumable.getConsumableId());
            return "耗材 " + consumable.getConsumableCode() + " 入库 " + quantity + "，当前库存："
                    + (latest == null ? "未知" : latest.getStock()) + " " + StringUtils.defaultString(consumable.getUnit(), "");
        });
    }

    @Tool("耗材出库：校验库存后减少库存并写入出库记录。需要耗材编号和数量，备注可留空。")
    @ToolPermission("lab:consumable:out")
    public String stockOutConsumable(@P("耗材编号") String consumableCode,
                                     @P("出库数量，必须大于0") Integer quantity,
                                     @P(value = "备注，可留空", required = false) String remark)
    {
        return safe("耗材出库失败", () -> {
            ILabConsumableService consumableService = SpringUtils.getBean(ILabConsumableService.class);
            LabConsumable consumable = consumableService.selectLabConsumableByCode(normalizeCode(consumableCode));
            if (consumable == null)
            {
                throw new ServiceException("未找到耗材：" + consumableCode);
            }
            consumableService.stockOut(consumable.getConsumableId(), quantity, remark, SecurityUtils.getUsername());
            LabConsumable latest = consumableService.selectLabConsumableById(consumable.getConsumableId());
            return "耗材 " + consumable.getConsumableCode() + " 出库 " + quantity + "，当前库存："
                    + (latest == null ? "未知" : latest.getStock()) + " " + StringUtils.defaultString(consumable.getUnit(), "");
        });
    }

    /* ========================= 权限范围与数据范围辅助 ========================= */

    private boolean isAdminOrLabAdmin()
    {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        return SecurityUtils.isAdmin(loginUser.getUserId()) || SecurityUtils.hasRole("lab_admin");
    }

    private void applyBorrowScope(LabBorrow borrow)
    {
        if (!isAdminOrLabAdmin())
        {
            borrow.setApplicantId(SecurityUtils.getUserId());
        }
    }

    private void applyRepairScope(LabRepair repair)
    {
        if (isAdminOrLabAdmin())
        {
            return;
        }
        if (SecurityUtils.hasRole("lab_repair"))
        {
            repair.setAssignee(SecurityUtils.getUsername());
        }
        else
        {
            repair.setReporterId(SecurityUtils.getUserId());
        }
    }

    private boolean canViewBorrow(LabBorrow borrow)
    {
        return isAdminOrLabAdmin() || SecurityUtils.getUserId().equals(borrow.getApplicantId());
    }

    private boolean canViewRepair(LabRepair repair)
    {
        if (isAdminOrLabAdmin())
        {
            return true;
        }
        if (SecurityUtils.hasRole("lab_repair"))
        {
            return SecurityUtils.getUsername().equals(repair.getAssignee());
        }
        return SecurityUtils.getUserId().equals(repair.getReporterId());
    }

    private boolean canManageBorrow(LabBorrow borrow)
    {
        return isAdminOrLabAdmin() || SecurityUtils.getUserId().equals(borrow.getApplicantId());
    }

    private boolean canFinishRepair(LabRepair repair)
    {
        return isAdminOrLabAdmin() || SecurityUtils.getUsername().equals(repair.getAssignee());
    }

    private boolean canAcceptRepair(LabRepair repair)
    {
        return isAdminOrLabAdmin() || SecurityUtils.getUserId().equals(repair.getReporterId());
    }

    /* ========================= 通用辅助 ========================= */

    private String safe(String actionName, Supplier<String> action)
    {
        try
        {
            return action.get();
        }
        catch (ServiceException e)
        {
            return actionName + "：" + e.getMessage();
        }
        catch (Exception e)
        {
            log.error("LabTool 执行失败：{}", actionName, e);
            return actionName + "：" + StringUtils.defaultString(e.getMessage(), "系统异常");
        }
    }

    private LabBorrow resolveBorrow(ILabBorrowService borrowService, String ref)
    {
        if (StringUtils.isBlank(ref))
        {
            return null;
        }
        String key = normalizeCode(ref);
        Long id = parseLong(key);
        if (id != null)
        {
            LabBorrow byId = borrowService.selectLabBorrowById(id);
            if (byId != null)
            {
                return byId;
            }
        }
        LabBorrow query = new LabBorrow();
        query.setApplyNo(key);
        List<LabBorrow> list = borrowService.selectLabBorrowList(query);
        for (LabBorrow item : list)
        {
            if (key.equals(item.getApplyNo()))
            {
                return item;
            }
        }
        return null;
    }

    private LabRepair resolveRepair(ILabRepairService repairService, String ref)
    {
        if (StringUtils.isBlank(ref))
        {
            return null;
        }
        String key = normalizeCode(ref);
        Long id = parseLong(key);
        if (id != null)
        {
            LabRepair byId = repairService.selectLabRepairById(id);
            if (byId != null)
            {
                return byId;
            }
        }
        LabRepair query = new LabRepair();
        query.setRepairNo(key);
        List<LabRepair> list = repairService.selectLabRepairList(query);
        for (LabRepair item : list)
        {
            if (key.equals(item.getRepairNo()))
            {
                return item;
            }
        }
        return null;
    }

    private String normalizeCode(String value)
    {
        if (StringUtils.isBlank(value))
        {
            return "";
        }
        String text = value.trim();
        int cut = text.length();
        for (String separator : new String[]{"（", "(", "：", ":", "，", ",", " ", "\t", "\n", "\r"})
        {
            int index = text.indexOf(separator);
            if (index > 0 && index < cut)
            {
                cut = index;
            }
        }
        return text.substring(0, cut).trim();
    }

    private Long parseLong(String value)
    {
        if (StringUtils.isBlank(value))
        {
            return null;
        }
        try
        {
            return Long.valueOf(value.trim());
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }

    private Date parseDate(String value, String fieldName)
    {
        if (StringUtils.isBlank(value))
        {
            return null;
        }
        String text = value.trim();
        String[] patterns = new String[]{"yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm", "yyyy-MM-dd"};
        for (String pattern : patterns)
        {
            SimpleDateFormat format = new SimpleDateFormat(pattern);
            format.setLenient(false);
            try
            {
                return format.parse(text);
            }
            catch (Exception ignored)
            {
                // 尝试下一种格式
            }
        }
        throw new ServiceException(fieldName + "格式不正确，请使用 yyyy-MM-dd HH:mm:ss、yyyy-MM-dd HH:mm 或 yyyy-MM-dd");
    }

    private String formatDate(Date date)
    {
        if (date == null)
        {
            return "未设置";
        }
        return new SimpleDateFormat("yyyy-MM-dd HH:mm").format(date);
    }

    private String nickname(LoginUser loginUser)
    {
        if (loginUser == null || loginUser.getUser() == null)
        {
            return SecurityUtils.getUsername();
        }
        return StringUtils.defaultIfBlank(loginUser.getUser().getNickName(), SecurityUtils.getUsername());
    }

    private boolean contains(String value, String keyword)
    {
        return StringUtils.isNotBlank(value) && value.toLowerCase().contains(keyword.toLowerCase());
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
