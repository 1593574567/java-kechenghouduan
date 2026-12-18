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
import com.ruoyi.lab.domain.LabBorrow;
import com.ruoyi.lab.service.ILabBorrowService;

/**
 * 实验室设备借用申请 控制器
 *
 * 数据权限：管理员 / 实验室管理员可查看全部；普通申请人只能查看自己的申请。
 *
 * @author ruoyi-langchain4j course design
 */
@RestController
@RequestMapping("/lab/borrow")
public class LabBorrowController extends BaseController
{
    @Autowired
    private ILabBorrowService labBorrowService;

    @PreAuthorize("@ss.hasPermi('lab:borrow:list')")
    @GetMapping("/list")
    public TableDataInfo list(LabBorrow borrow)
    {
        applyDataScope(borrow);
        startPage();
        List<LabBorrow> list = labBorrowService.selectLabBorrowList(borrow);
        return getDataTable(list);
    }

    /**
     * 逾期未归还借用列表：已借出且 end_time 早于当前数据库时间，按当前账号数据范围过滤。
     */
    @PreAuthorize("@ss.hasPermi('lab:borrow:list')")
    @GetMapping("/overdue")
    public TableDataInfo overdue(LabBorrow borrow)
    {
        applyDataScope(borrow);
        startPage();
        List<LabBorrow> list = labBorrowService.selectOverdueBorrowList(borrow);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('lab:borrow:export')")
    @Log(title = "借用管理", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, LabBorrow borrow)
    {
        applyDataScope(borrow);
        List<LabBorrow> list = labBorrowService.selectLabBorrowList(borrow);
        ExcelUtil<LabBorrow> util = new ExcelUtil<LabBorrow>(LabBorrow.class);
        util.exportExcel(response, list, "借用申请");
    }

    @PreAuthorize("@ss.hasPermi('lab:borrow:query')")
    @GetMapping("/{borrowId}")
    public AjaxResult getInfo(@PathVariable Long borrowId)
    {
        LabBorrow borrow = labBorrowService.selectLabBorrowById(borrowId);
        if (borrow == null)
        {
            return error("借用申请不存在");
        }
        if (!isAdminOrLabAdmin() && !getUserId().equals(borrow.getApplicantId()))
        {
            return error("无权查看该借用申请");
        }
        return success(borrow);
    }

    @PreAuthorize("@ss.hasPermi('lab:borrow:add')")
    @Log(title = "借用管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody LabBorrow borrow)
    {
        borrow.setApplicantId(getUserId());
        borrow.setApplicantName(getLoginUser().getUser().getNickName());
        borrow.setCreateBy(getUsername());
        return toAjax(labBorrowService.insertLabBorrow(borrow));
    }

    @PreAuthorize("@ss.hasPermi('lab:borrow:edit')")
    @Log(title = "借用管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody LabBorrow borrow)
    {
        borrow.setUpdateBy(getUsername());
        return toAjax(labBorrowService.updateLabBorrow(borrow));
    }

    @PreAuthorize("@ss.hasPermi('lab:borrow:remove')")
    @Log(title = "借用管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{borrowIds}")
    public AjaxResult remove(@PathVariable Long[] borrowIds)
    {
        return toAjax(labBorrowService.deleteLabBorrowByIds(borrowIds));
    }

    /**
     * 审批：通过或驳回
     */
    @PreAuthorize("@ss.hasPermi('lab:borrow:approve')")
    @Log(title = "借用审批", businessType = BusinessType.UPDATE)
    @PutMapping("/approve/{borrowId}")
    public AjaxResult approve(@PathVariable Long borrowId,
                              @RequestParam(value = "approved", defaultValue = "true") boolean approved,
                              @RequestParam(value = "approveRemark", required = false) String approveRemark)
    {
        labBorrowService.approveLabBorrow(borrowId, approved, approveRemark, getUsername());
        return success();
    }

    /**
     * 办理借出
     */
    @PreAuthorize("@ss.hasPermi('lab:borrow:issue')")
    @Log(title = "办理借出", businessType = BusinessType.UPDATE)
    @PutMapping("/issue/{borrowId}")
    public AjaxResult issue(@PathVariable Long borrowId)
    {
        labBorrowService.issueLabBorrow(borrowId, getUsername());
        return success();
    }

    /**
     * 归还登记
     */
    @PreAuthorize("@ss.hasPermi('lab:borrow:return')")
    @Log(title = "归还登记", businessType = BusinessType.UPDATE)
    @PutMapping("/return/{borrowId}")
    public AjaxResult returnDevice(@PathVariable Long borrowId)
    {
        LabBorrow borrow = labBorrowService.selectLabBorrowById(borrowId);
        if (borrow == null)
        {
            return error("借用申请不存在");
        }
        if (!isAdminOrLabAdmin() && !getUserId().equals(borrow.getApplicantId()))
        {
            return error("只能归还自己的借用申请");
        }
        labBorrowService.returnLabBorrow(borrowId, getUsername());
        return success();
    }

    /**
     * 取消申请
     */
    @PreAuthorize("@ss.hasPermi('lab:borrow:cancel')")
    @Log(title = "取消借用", businessType = BusinessType.UPDATE)
    @PutMapping("/cancel/{borrowId}")
    public AjaxResult cancel(@PathVariable Long borrowId)
    {
        LabBorrow borrow = labBorrowService.selectLabBorrowById(borrowId);
        if (borrow == null)
        {
            return error("借用申请不存在");
        }
        if (!isAdminOrLabAdmin() && !getUserId().equals(borrow.getApplicantId()))
        {
            return error("只能取消自己的借用申请");
        }
        labBorrowService.cancelLabBorrow(borrowId, getUsername());
        return success();
    }

    private void applyDataScope(LabBorrow borrow)
    {
        if (!isAdminOrLabAdmin())
        {
            // 普通申请人只能看自己的申请（数据权限）
            borrow.setApplicantId(getUserId());
        }
    }

    private boolean isAdminOrLabAdmin()
    {
        return SecurityUtils.isAdmin(getUserId()) || SecurityUtils.hasRole("lab_admin");
    }
}
