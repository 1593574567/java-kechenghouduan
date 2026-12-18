package com.ruoyi.lab.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.lab.domain.LabBorrow;
import com.ruoyi.lab.domain.LabDevice;
import com.ruoyi.lab.mapper.LabBorrowMapper;
import com.ruoyi.lab.mapper.LabDeviceMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 设备借用业务规则单元测试。
 */
@ExtendWith(MockitoExtension.class)
class LabBorrowServiceImplTest
{
    @Mock
    private LabBorrowMapper labBorrowMapper;

    @Mock
    private LabDeviceMapper labDeviceMapper;

    @InjectMocks
    private LabBorrowServiceImpl labBorrowService;

    @Test
    @DisplayName("进行中的借用申请不能删除，单条和批量删除都应被拒绝")
    void deleteBorrowRejectsInProgressBorrow()
    {
        LabBorrow borrow = new LabBorrow();
        borrow.setBorrowId(1L);
        borrow.setStatus("2");
        when(labBorrowMapper.selectLabBorrowById(1L)).thenReturn(borrow);

        ServiceException single = assertThrows(ServiceException.class,
                () -> labBorrowService.deleteLabBorrowById(1L));
        assertTrue(single.getMessage().contains("进行中的借用申请"));

        ServiceException batch = assertThrows(ServiceException.class,
                () -> labBorrowService.deleteLabBorrowByIds(new Long[]{1L}));
        assertTrue(batch.getMessage().contains("进行中的借用申请"));

        verify(labBorrowMapper, never()).deleteLabBorrowById(1L);
        verify(labBorrowMapper, never()).deleteLabBorrowByIds(any(Long[].class));
    }

    @Test
    @DisplayName("修改借用设备时，新设备已有进行中申请应被拒绝")
    void updateBorrowRejectsDeviceWithActiveBorrow()
    {
        LabBorrow old = new LabBorrow();
        old.setBorrowId(10L);
        old.setDeviceId(1L);
        old.setStatus("0");
        when(labBorrowMapper.selectLabBorrowById(10L)).thenReturn(old);

        LabDevice target = new LabDevice();
        target.setDeviceId(2L);
        target.setStatus("0");
        when(labDeviceMapper.selectLabDeviceById(2L)).thenReturn(target);
        when(labBorrowMapper.countActiveByDeviceId(2L)).thenReturn(1);

        LabBorrow request = new LabBorrow();
        request.setBorrowId(10L);
        request.setDeviceId(2L);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> labBorrowService.updateLabBorrow(request));

        assertTrue(exception.getMessage().contains("已有进行中的借用申请"));
        verify(labBorrowMapper, never()).updateLabBorrow(any(LabBorrow.class));
    }

    @Test
    @DisplayName("逾期借用只统计已借出且 end_time 早于当前时间的记录")
    void countOverdueBorrowsUsesStatusAndEndTime()
    {
        Date now = new Date(1_700_000_000_000L);
        long hour = 60L * 60 * 1000;
        long day = 24L * hour;

        LabBorrow overdue = borrow("2", new Date(now.getTime() - hour));
        LabBorrow exactlyNow = borrow("2", new Date(now.getTime()));
        LabBorrow future = borrow("2", new Date(now.getTime() + day));
        LabBorrow returned = borrow("3", new Date(now.getTime() - day));
        LabBorrow notIssued = borrow("1", new Date(now.getTime() - day));
        LabBorrow noEndTime = borrow("2", null);
        List<LabBorrow> borrows = Arrays.asList(overdue, exactlyNow, future, returned, notIssued, noEndTime);

        int count = labBorrowService.countOverdueBorrows(borrows, now);

        assertEquals(1, count);
        assertEquals(0, labBorrowService.countOverdueBorrows(null, now));
    }

    private LabBorrow borrow(String status, Date endTime)
    {
        LabBorrow borrow = new LabBorrow();
        borrow.setStatus(status);
        borrow.setEndTime(endTime);
        return borrow;
    }
}
