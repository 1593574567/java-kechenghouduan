package com.ruoyi.web.controller.lab;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.lab.domain.LabBorrow;
import com.ruoyi.lab.domain.LabConsumable;
import com.ruoyi.lab.domain.LabDevice;
import com.ruoyi.lab.domain.LabRepair;
import com.ruoyi.lab.service.ILabBorrowService;
import com.ruoyi.lab.service.ILabConsumableService;
import com.ruoyi.lab.service.ILabDeviceService;
import com.ruoyi.lab.service.ILabInspectionService;
import com.ruoyi.lab.service.ILabRepairService;

/**
 * 实验室概览统计 控制器
 *
 * @author ruoyi-langchain4j course design
 */
@RestController
@RequestMapping("/lab/dashboard")
public class LabDashboardController extends BaseController
{
    @Autowired
    private ILabDeviceService labDeviceService;

    @Autowired
    private ILabBorrowService labBorrowService;

    @Autowired
    private ILabRepairService labRepairService;

    @Autowired
    private ILabConsumableService labConsumableService;

    @Autowired
    private ILabInspectionService labInspectionService;

    @PreAuthorize("@ss.hasPermi('lab:dashboard:list')")
    @GetMapping("/stats")
    public AjaxResult stats()
    {
        Map<String, Object> data = new LinkedHashMap<>();
        boolean allScope = isAdminOrLabAdmin();

        List<LabDevice> devices = labDeviceService.selectLabDeviceList(new LabDevice());
        Map<String, Integer> deviceStatus = new LinkedHashMap<>();
        for (LabDevice device : devices)
        {
            deviceStatus.merge(device.getStatus() == null ? "unknown" : device.getStatus(), 1, Integer::sum);
        }

        LabBorrow borrowQuery = new LabBorrow();
        LabRepair repairQuery = new LabRepair();
        if (!allScope)
        {
            borrowQuery.setApplicantId(getUserId());
            if (SecurityUtils.hasRole("lab_repair"))
            {
                repairQuery.setAssignee(getUsername());
            }
            else
            {
                repairQuery.setReporterId(getUserId());
            }
        }
        List<LabBorrow> borrows = labBorrowService.selectLabBorrowList(borrowQuery);
        List<LabRepair> repairs = labRepairService.selectLabRepairList(repairQuery);
        int overdueBorrow = labBorrowService.countOverdueBorrows(borrows, new Date());

        Map<String, Integer> borrowStatus = new LinkedHashMap<>();
        int pendingBorrow = 0;
        for (LabBorrow borrow : borrows)
        {
            borrowStatus.merge(borrow.getStatus() == null ? "unknown" : borrow.getStatus(), 1, Integer::sum);
            if ("0".equals(borrow.getStatus()))
            {
                pendingBorrow++;
            }
        }
        Map<String, Integer> repairStatus = new LinkedHashMap<>();
        int pendingRepair = 0;
        int waitingAccept = 0;
        for (LabRepair repair : repairs)
        {
            repairStatus.merge(repair.getStatus() == null ? "unknown" : repair.getStatus(), 1, Integer::sum);
            if ("0".equals(repair.getStatus()))
            {
                pendingRepair++;
            }
            if ("2".equals(repair.getStatus()))
            {
                waitingAccept++;
            }
        }

        List<LabConsumable> lowStock = new ArrayList<>();
        List<LabConsumable> consumables = labConsumableService.selectLabConsumableList(new LabConsumable());
        for (LabConsumable consumable : consumables)
        {
            if (consumable.getStock() != null && consumable.getMinStock() != null
                    && consumable.getStock() <= consumable.getMinStock())
            {
                lowStock.add(consumable);
            }
        }

        data.put("deviceTotal", devices.size());
        data.put("deviceStatus", deviceStatus);
        data.put("borrowStatus", borrowStatus);
        data.put("repairStatus", repairStatus);
        data.put("pendingBorrow", pendingBorrow);
        data.put("pendingRepair", pendingRepair);
        data.put("waitingAccept", waitingAccept);
        data.put("overdueBorrow", overdueBorrow);
        data.put("lowStockCount", lowStock.size());
        data.put("lowStock", lowStock);
        data.put("pendingInspection", labInspectionService.countPendingInspection());
        data.put("borrowMonth", labBorrowService.selectBorrowMonthStats());
        data.put("repairMonth", labRepairService.selectRepairMonthStats());
        return success(data);
    }

    private boolean isAdminOrLabAdmin()
    {
        return SecurityUtils.isAdmin(getUserId()) || SecurityUtils.hasRole("lab_admin");
    }
}
