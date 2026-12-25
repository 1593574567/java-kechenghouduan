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
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.lab.domain.LabInspection;
import com.ruoyi.lab.service.ILabInspectionService;

/**
 * 实验室设备巡检记录 控制器
 *
 * @author ruoyi-langchain4j course design
 */
@RestController
@RequestMapping("/lab/inspection")
public class LabInspectionController extends BaseController
{
    @Autowired
    private ILabInspectionService labInspectionService;

    @PreAuthorize("@ss.hasPermi('lab:inspection:list')")
    @GetMapping("/list")
    public TableDataInfo list(LabInspection inspection)
    {
        startPage();
        List<LabInspection> list = labInspectionService.selectLabInspectionList(inspection);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('lab:inspection:export')")
    @Log(title = "设备巡检", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, LabInspection inspection)
    {
        List<LabInspection> list = labInspectionService.selectLabInspectionList(inspection);
        ExcelUtil<LabInspection> util = new ExcelUtil<LabInspection>(LabInspection.class);
        util.exportExcel(response, list, "设备巡检记录");
    }

    @PreAuthorize("@ss.hasPermi('lab:inspection:query')")
    @GetMapping("/{inspectionId}")
    public AjaxResult getInfo(@PathVariable Long inspectionId)
    {
        return success(labInspectionService.selectLabInspectionById(inspectionId));
    }

    @PreAuthorize("@ss.hasPermi('lab:inspection:add')")
    @Log(title = "设备巡检", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody LabInspection inspection)
    {
        inspection.setInspector(currentNickName());
        inspection.setCreateBy(getUsername());
        return toAjax(labInspectionService.insertLabInspection(inspection));
    }

    @PreAuthorize("@ss.hasPermi('lab:inspection:edit')")
    @Log(title = "设备巡检", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody LabInspection inspection)
    {
        inspection.setUpdateBy(getUsername());
        return toAjax(labInspectionService.updateLabInspection(inspection));
    }

    @PreAuthorize("@ss.hasPermi('lab:inspection:remove')")
    @Log(title = "设备巡检", businessType = BusinessType.DELETE)
    @DeleteMapping("/{inspectionIds}")
    public AjaxResult remove(@PathVariable Long[] inspectionIds)
    {
        return toAjax(labInspectionService.deleteLabInspectionByIds(inspectionIds));
    }

    /**
     * 处理异常巡检记录
     */
    @PreAuthorize("@ss.hasPermi('lab:inspection:handle')")
    @Log(title = "巡检异常处理", businessType = BusinessType.UPDATE)
    @PutMapping("/handle/{inspectionId}")
    public AjaxResult handle(@PathVariable Long inspectionId, @RequestParam("handleRemark") String handleRemark)
    {
        labInspectionService.handleInspection(inspectionId, handleRemark, getUsername());
        return success();
    }

    private String currentNickName()
    {
        String nickName = getLoginUser() == null || getLoginUser().getUser() == null
                ? null : getLoginUser().getUser().getNickName();
        return StringUtils.isBlank(nickName) ? getUsername() : nickName;
    }
}
