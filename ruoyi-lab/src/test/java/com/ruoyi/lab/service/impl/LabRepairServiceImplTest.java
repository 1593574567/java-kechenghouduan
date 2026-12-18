package com.ruoyi.lab.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.lab.domain.LabDevice;
import com.ruoyi.lab.domain.LabRepair;
import com.ruoyi.lab.mapper.LabDeviceMapper;
import com.ruoyi.lab.mapper.LabRepairMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 设备报修业务规则单元测试。
 */
@ExtendWith(MockitoExtension.class)
class LabRepairServiceImplTest
{
    @Mock
    private LabRepairMapper labRepairMapper;

    @Mock
    private LabDeviceMapper labDeviceMapper;

    @InjectMocks
    private LabRepairServiceImpl labRepairService;

    private LabDevice inStockDevice;

    @BeforeEach
    void setUp()
    {
        inStockDevice = new LabDevice();
        inStockDevice.setDeviceId(3L);
        inStockDevice.setDeviceCode("DEV-003");
        inStockDevice.setDeviceName("数字万用表");
        inStockDevice.setStatus("0");
    }

    @Test
    @DisplayName("已有待派单/处理中工单时拒绝重复报修")
    void insertLabRepairRejectsDuplicateActiveRepair()
    {
        LabRepair existing = new LabRepair();
        existing.setDeviceId(3L);
        existing.setStatus("0");

        when(labDeviceMapper.selectLabDeviceById(3L)).thenReturn(inStockDevice);
        when(labRepairMapper.selectLabRepairList(any(LabRepair.class))).thenReturn(List.of(existing));

        LabRepair request = new LabRepair();
        request.setDeviceId(3L);
        request.setFaultDesc("开机后显示异常");
        request.setFaultLevel("2");

        ServiceException exception = assertThrows(ServiceException.class,
                () -> labRepairService.insertLabRepair(request));

        assertTrue(exception.getMessage().contains("进行中的维修工单"));
        verify(labRepairMapper, never()).insertLabRepair(any(LabRepair.class));
    }

    @Test
    @DisplayName("历史已完成工单不阻止新报修，新工单默认待派单并保存故障等级")
    void insertLabRepairCreatesPendingOrderAndFillsDefaults()
    {
        LabRepair completed = new LabRepair();
        completed.setDeviceId(3L);
        completed.setStatus("3");

        when(labDeviceMapper.selectLabDeviceById(3L)).thenReturn(inStockDevice);
        when(labRepairMapper.selectLabRepairList(any(LabRepair.class))).thenReturn(Collections.singletonList(completed));
        when(labRepairMapper.insertLabRepair(any(LabRepair.class))).thenReturn(1);

        LabRepair request = new LabRepair();
        request.setDeviceId(3L);
        request.setFaultDesc("开机后显示异常");
        request.setFaultLevel("2");

        int rows = labRepairService.insertLabRepair(request);
        ArgumentCaptor<LabRepair> captor = ArgumentCaptor.forClass(LabRepair.class);
        verify(labRepairMapper).insertLabRepair(captor.capture());
        LabRepair saved = captor.getValue();

        assertEquals(1, rows);
        assertEquals("0", saved.getStatus());
        assertEquals("2", saved.getFaultLevel());
        assertTrue(saved.getRepairNo().startsWith("RP"));
        assertEquals("", saved.getAssignee());
    }

    @Test
    @DisplayName("非法故障等级应被拒绝")
    void insertLabRepairRejectsInvalidFaultLevel()
    {
        when(labDeviceMapper.selectLabDeviceById(3L)).thenReturn(inStockDevice);
        when(labRepairMapper.selectLabRepairList(any(LabRepair.class))).thenReturn(Collections.emptyList());

        LabRepair request = new LabRepair();
        request.setDeviceId(3L);
        request.setFaultDesc("异常");
        request.setFaultLevel("9");

        ServiceException exception = assertThrows(ServiceException.class,
                () -> labRepairService.insertLabRepair(request));

        assertTrue(exception.getMessage().contains("非法的故障等级"));
    }

    @Test
    @DisplayName("进行中的维修工单不能删除")
    void deleteLabRepairByIdRejectsInProgressRepair()
    {
        LabRepair repair = new LabRepair();
        repair.setRepairId(99L);
        repair.setStatus("1");
        when(labRepairMapper.selectLabRepairById(99L)).thenReturn(repair);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> labRepairService.deleteLabRepairById(99L));

        assertTrue(exception.getMessage().contains("进行中的维修工单"));
        verify(labRepairMapper, never()).deleteLabRepairById(99L);
    }
}
