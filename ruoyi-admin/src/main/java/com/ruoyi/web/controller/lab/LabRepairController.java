package com.ruoyi.web.controller.lab;

import java.util.List;
import javax.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.lab.domain.LabRepair;
import com.ruoyi.lab.service.ILabRepairService;

/**
 * 实验室设备维修工单 控制器
 *
 * 数据权限：管理员 / 实验室管理员可查看全部；维修员只能看派给自己的工单；
 * 普通申请人只能看自己提交的报修。
 *
 * @author ruoyi-langchain4j course design
 */
@RestController
@RequestMapping("/lab/repair")
public class LabRepairController extends BaseController
{
    @Autowired
    private ILabRepairService labRepairService;

    @PreAuthorize("@ss.hasPermi('lab:repair:list')")
    @GetMapping("/list")
    public TableDataInfo list(LabRepair repair)
    {
        applyDataScope(repair);
        startPage();
        List<LabRepair> list = labRepairService.selectLabRepairList(repair);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('lab:repair:export')")
    @Log(title = "维修工单", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, LabRepair repair)
    {
        applyDataScope(repair);
        List<LabRepair> list = labRepairService.selectLabRepairList(repair);
        ExcelUtil<LabRepair> util = new ExcelUtil<LabRepair>(LabRepair.class);
        util.exportExcel(response, list, "维修工单");
    }

    @PreAuthorize("@ss.hasPermi('lab:repair:query')")
    @GetMapping("/{repairId}")
    public AjaxResult getInfo(@PathVariable Long repairId)
    {
        LabRepair repair = labRepairService.selectLabRepairById(repairId);
        if (repair == null)
        {
            return error("维修工单不存在");
        }
        if (!canView(repair))
        {
            return error("无权查看该维修工单");
        }
        return success(repair);
    }

    @PreAuthorize("@ss.hasPermi('lab:repair:add')")
    @Log(title = "维修工单", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody LabRepair repair)
    {
        repair.setReporterId(getUserId());
        repair.setReporterName(getLoginUser().getUser().getNickName());
        repair.setCreateBy(getUsername());
        return toAjax(labRepairService.insertLabRepair(repair));
    }

    @PreAuthorize("@ss.hasPermi('lab:repair:edit')")
    @Log(title = "维修工单", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody LabRepair repair)
    {
        repair.setUpdateBy(getUsername());
        return toAjax(labRepairService.updateLabRepair(repair));
    }

    @PreAuthorize("@ss.hasPermi('lab:repair:remove')")
    @Log(title = "维修工单", businessType = BusinessType.DELETE)
    @DeleteMapping("/{repairIds}")
    public AjaxResult remove(@PathVariable Long[] repairIds)
    {
        return toAjax(labRepairService.deleteLabRepairByIds(repairIds));
    }

    /**
     * 派单
     */
    @PreAuthorize("@ss.hasPermi('lab:repair:assign')")
    @Log(title = "维修派单", businessType = BusinessType.UPDATE)
    @PutMapping("/assign/{repairId}")
    public AjaxResult assign(@PathVariable Long repairId, @RequestParam("assignee") String assignee)
    {
        labRepairService.assignLabRepair(repairId, assignee, getUsername());
        return success();
    }

    /**
     * 完成维修
     */
    @PreAuthorize("@ss.hasPermi('lab:repair:finish')")
    @Log(title = "完成维修", businessType = BusinessType.UPDATE)
    @PutMapping("/finish/{repairId}")
    public AjaxResult finish(@PathVariable Long repairId, @RequestParam("repairResult") String repairResult)
    {
        LabRepair repair = labRepairService.selectLabRepairById(repairId);
        if (repair == null)
        {
            return error("维修工单不存在");
        }
        if (!isAdminOrLabAdmin() && !getUsername().equals(repair.getAssignee()))
        {
            return error("只能处理派给自己的维修工单");
        }
        labRepairService.finishLabRepair(repairId, repairResult, getUsername());
        return success();
    }

    /**
     * 验收
     */
    @PreAuthorize("@ss.hasPermi('lab:repair:accept')")
    @Log(title = "维修验收", businessType = BusinessType.UPDATE)
    @PutMapping("/accept/{repairId}")
    public AjaxResult accept(@PathVariable Long repairId,
                             @RequestParam(value = "accepted", defaultValue = "true") boolean accepted,
                             @RequestParam(value = "acceptRemark", required = false) String acceptRemark)
    {
        LabRepair repair = labRepairService.selectLabRepairById(repairId);
        if (repair == null)
        {
            return error("维修工单不存在");
        }
        if (!isAdminOrLabAdmin() && !getUserId().equals(repair.getReporterId()))
        {
            return error("只能验收自己提交的维修工单");
        }
        labRepairService.acceptLabRepair(repairId, accepted, acceptRemark, getUsername());
        return success();
    }

    /**
     * 取消工单
     */
    @PreAuthorize("@ss.hasPermi('lab:repair:cancel')")
    @Log(title = "取消维修", businessType = BusinessType.UPDATE)
    @PutMapping("/cancel/{repairId}")
    public AjaxResult cancel(@PathVariable Long repairId)
    {
        LabRepair repair = labRepairService.selectLabRepairById(repairId);
        if (repair == null)
        {
            return error("维修工单不存在");
        }
        if (!isAdminOrLabAdmin() && !getUserId().equals(repair.getReporterId()))
        {
            return error("只能取消自己提交的维修工单");
        }
        labRepairService.cancelLabRepair(repairId, getUsername());
        return success();
    }

    private void applyDataScope(LabRepair repair)
    {
        if (isAdminOrLabAdmin())
        {
            return;
        }
        if (SecurityUtils.hasRole("lab_repair"))
        {
            repair.setAssignee(getUsername());
        }
        else
        {
            repair.setReporterId(getUserId());
        }
    }

    private boolean canView(LabRepair repair)
    {
        if (isAdminOrLabAdmin())
        {
            return true;
        }
        if (SecurityUtils.hasRole("lab_repair"))
        {
            return getUsername().equals(repair.getAssignee());
        }
        return getUserId().equals(repair.getReporterId());
    }

    private boolean isAdminOrLabAdmin()
    {
        return SecurityUtils.isAdmin(getUserId()) || SecurityUtils.hasRole("lab_admin");
    }
}
