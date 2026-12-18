package com.ruoyi.lab.service;

import java.util.List;
import java.util.Map;
import java.util.Date;
import com.ruoyi.lab.domain.LabBorrow;

/**
 * 实验室设备借用申请 服务层
 *
 * @author ruoyi-langchain4j course design
 */
public interface ILabBorrowService
{
    LabBorrow selectLabBorrowById(Long borrowId);

    List<LabBorrow> selectLabBorrowList(LabBorrow borrow);

    /** 查询逾期未归还的借用申请：已借出（status=2）且 end_time 早于数据库当前时间。 */
    List<LabBorrow> selectOverdueBorrowList(LabBorrow borrow);

    /** 实时计算借用列表中的逾期数量：已借出且 end_time 早于 now。 */
    int countOverdueBorrows(List<LabBorrow> borrows, Date now);

    int insertLabBorrow(LabBorrow borrow);

    int updateLabBorrow(LabBorrow borrow);

    int deleteLabBorrowById(Long borrowId);

    int deleteLabBorrowByIds(Long[] borrowIds);

    /**
     * 审批借用申请
     *
     * @param borrowId 申请ID
     * @param approved true 通过 / false 驳回
     * @param approveRemark 审批意见
     * @param operator 审批人
     */
    void approveLabBorrow(Long borrowId, boolean approved, String approveRemark, String operator);

    /** 办理借出：申请已批准 -> 已借出，设备状态 -> 借出 */
    void issueLabBorrow(Long borrowId, String operator);

    /** 归还登记：已借出 -> 已归还，设备状态 -> 在库 */
    void returnLabBorrow(Long borrowId, String operator);

    /** 取消申请：待审批 -> 已取消 */
    void cancelLabBorrow(Long borrowId, String operator);

    /** 按月统计借用申请数量 */
    List<Map<String, Object>> selectBorrowMonthStats();
}
