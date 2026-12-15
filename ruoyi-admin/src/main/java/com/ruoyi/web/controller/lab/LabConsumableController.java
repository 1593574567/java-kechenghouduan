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
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.lab.domain.LabConsumable;
import com.ruoyi.lab.domain.LabConsumableRecord;
import com.ruoyi.lab.service.ILabConsumableService;

/**
 * 实验室耗材库存 控制器
 *
 * @author ruoyi-langchain4j course design
 */
@RestController
@RequestMapping("/lab/consumable")
public class LabConsumableController extends BaseController
{
    @Autowired
    private ILabConsumableService labConsumableService;

    @PreAuthorize("@ss.hasPermi('lab:consumable:list')")
    @GetMapping("/list")
    public TableDataInfo list(LabConsumable consumable)
    {
        startPage();
        List<LabConsumable> list = labConsumableService.selectLabConsumableList(consumable);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('lab:consumable:export')")
    @Log(title = "耗材库存", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, LabConsumable consumable)
    {
        List<LabConsumable> list = labConsumableService.selectLabConsumableList(consumable);
        ExcelUtil<LabConsumable> util = new ExcelUtil<LabConsumable>(LabConsumable.class);
        util.exportExcel(response, list, "耗材库存");
    }

    @PreAuthorize("@ss.hasPermi('lab:consumable:query')")
    @GetMapping("/{consumableId}")
    public AjaxResult getInfo(@PathVariable Long consumableId)
    {
        return success(labConsumableService.selectLabConsumableById(consumableId));
    }

    @PreAuthorize("@ss.hasPermi('lab:consumable:add')")
    @Log(title = "耗材库存", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody LabConsumable consumable)
    {
        consumable.setCreateBy(getUsername());
        return toAjax(labConsumableService.insertLabConsumable(consumable));
    }

    @PreAuthorize("@ss.hasPermi('lab:consumable:edit')")
    @Log(title = "耗材库存", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody LabConsumable consumable)
    {
        consumable.setUpdateBy(getUsername());
        return toAjax(labConsumableService.updateLabConsumable(consumable));
    }

    @PreAuthorize("@ss.hasPermi('lab:consumable:remove')")
    @Log(title = "耗材库存", businessType = BusinessType.DELETE)
    @DeleteMapping("/{consumableIds}")
    public AjaxResult remove(@PathVariable Long[] consumableIds)
    {
        return toAjax(labConsumableService.deleteLabConsumableByIds(consumableIds));
    }

    @PreAuthorize("@ss.hasPermi('lab:consumable:in')")
    @Log(title = "耗材入库", businessType = BusinessType.INSERT)
    @PostMapping("/in/{consumableId}")
    public AjaxResult stockIn(@PathVariable Long consumableId,
                              @RequestParam("quantity") Integer quantity,
                              @RequestParam(value = "remark", required = false) String remark)
    {
        labConsumableService.stockIn(consumableId, quantity, remark, getUsername());
        return success();
    }

    @PreAuthorize("@ss.hasPermi('lab:consumable:out')")
    @Log(title = "耗材出库", businessType = BusinessType.INSERT)
    @PostMapping("/out/{consumableId}")
    public AjaxResult stockOut(@PathVariable Long consumableId,
                               @RequestParam("quantity") Integer quantity,
                               @RequestParam(value = "remark", required = false) String remark)
    {
        labConsumableService.stockOut(consumableId, quantity, remark, getUsername());
        return success();
    }

    @PreAuthorize("@ss.hasPermi('lab:consumable:query')")
    @GetMapping("/records")
    public TableDataInfo records(LabConsumableRecord record)
    {
        startPage();
        List<LabConsumableRecord> list = labConsumableService.selectLabConsumableRecordList(record);
        return getDataTable(list);
    }
}
