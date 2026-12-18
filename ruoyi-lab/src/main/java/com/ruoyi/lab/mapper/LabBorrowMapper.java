package com.ruoyi.lab.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.lab.domain.LabBorrow;

/**
 * 实验室设备借用申请 数据层
 *
 * @author ruoyi-langchain4j course design
 */
public interface LabBorrowMapper
{
    LabBorrow selectLabBorrowById(Long borrowId);

    List<LabBorrow> selectLabBorrowList(LabBorrow borrow);

    /** 查询已借出且已超过预计归还时间的借用申请（status=2 且 end_time < now()） */
    List<LabBorrow> selectOverdueBorrowList(LabBorrow borrow);

    int insertLabBorrow(LabBorrow borrow);

    int updateLabBorrow(LabBorrow borrow);

    int deleteLabBorrowById(Long borrowId);

    int deleteLabBorrowByIds(Long[] borrowIds);

    /** 统计某设备处于待审批/已批准/已借出状态的申请数，防止重复申请 */
    int countActiveByDeviceId(@Param("deviceId") Long deviceId);

    /** 按月统计借用申请数量（仪表盘趋势图） */
    List<Map<String, Object>> selectBorrowMonthStats();
}
