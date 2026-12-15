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
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.lab.domain.LabDevice;
import com.ruoyi.lab.service.ILabDeviceService;

/**
 * 实验室设备台账 控制器
 *
 * @author ruoyi-langchain4j course design
 */
@RestController
@RequestMapping("/lab/device")
public class LabDeviceController extends BaseController
{
    @Autowired
    private ILabDeviceService labDeviceService;

    @PreAuthorize("@ss.hasPermi('lab:device:list')")
    @GetMapping("/list")
    public TableDataInfo list(LabDevice device)
    {
        startPage();
        List<LabDevice> list = labDeviceService.selectLabDeviceList(device);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('lab:device:export')")
    @Log(title = "设备台账", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, LabDevice device)
    {
        List<LabDevice> list = labDeviceService.selectLabDeviceList(device);
        ExcelUtil<LabDevice> util = new ExcelUtil<LabDevice>(LabDevice.class);
        util.exportExcel(response, list, "设备台账");
    }

    @PreAuthorize("@ss.hasPermi('lab:device:query')")
    @GetMapping("/{deviceId}")
    public AjaxResult getInfo(@PathVariable Long deviceId)
    {
        return success(labDeviceService.selectLabDeviceById(deviceId));
    }

    @PreAuthorize("@ss.hasPermi('lab:device:add')")
    @Log(title = "设备台账", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody LabDevice device)
    {
        device.setCreateBy(getUsername());
        return toAjax(labDeviceService.insertLabDevice(device));
    }

    @PreAuthorize("@ss.hasPermi('lab:device:edit')")
    @Log(title = "设备台账", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody LabDevice device)
    {
        device.setUpdateBy(getUsername());
        return toAjax(labDeviceService.updateLabDevice(device));
    }

    @PreAuthorize("@ss.hasPermi('lab:device:remove')")
    @Log(title = "设备台账", businessType = BusinessType.DELETE)
    @DeleteMapping("/{deviceIds}")
    public AjaxResult remove(@PathVariable Long[] deviceIds)
    {
        return toAjax(labDeviceService.deleteLabDeviceByIds(deviceIds));
    }
}
