package com.ruoyi.lab.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.lab.domain.LabDevice;
import com.ruoyi.lab.domain.LabInspection;
import com.ruoyi.lab.mapper.LabDeviceMapper;
import com.ruoyi.lab.mapper.LabInspectionMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 设备巡检业务规则单元测试。
 */
@ExtendWith(MockitoExtension.class)
class LabInspectionServiceImplTest
{
    @Mock
    private LabInspectionMapper labInspectionMapper;

    @Mock
    private LabDeviceMapper labDeviceMapper;

    @InjectMocks
    private LabInspectionServiceImpl labInspectionService;

    @Test
    @DisplayName("正常巡检默认已处理，自动生成巡检单号和巡检时间")
    void insertNormalInspectionDefaults()
    {
        LabDevice device = new LabDevice();
        device.setDeviceId(1L);
        when(labDeviceMapper.selectLabDeviceById(1L)).thenReturn(device);

        LabInspection inspection = new LabInspection();
        inspection.setDeviceId(1L);
        inspection.setInspector("实验室管理员");

        labInspectionService.insertLabInspection(inspection);

        ArgumentCaptor<LabInspection> captor = ArgumentCaptor.forClass(LabInspection.class);
        verify(labInspectionMapper).insertLabInspection(captor.capture());
        LabInspection saved = captor.getValue();
        assertEquals("0", saved.getResult());
        assertEquals("1", saved.getHandleStatus());
        assertTrue(saved.getInspectionNo().startsWith("XJ"));
        assertNotNull(saved.getInspectTime());
    }

    @Test
    @DisplayName("异常巡检未填写异常描述时拒绝新增")
    void insertAbnormalInspectionRequiresIssueDesc()
    {
        LabDevice device = new LabDevice();
        device.setDeviceId(1L);
        when(labDeviceMapper.selectLabDeviceById(1L)).thenReturn(device);

        LabInspection inspection = new LabInspection();
        inspection.setDeviceId(1L);
        inspection.setInspector("实验室管理员");
        inspection.setResult("1");

        ServiceException exception = assertThrows(ServiceException.class,
                () -> labInspectionService.insertLabInspection(inspection));
        assertTrue(exception.getMessage().contains("异常描述"));
        verify(labInspectionMapper, never()).insertLabInspection(any(LabInspection.class));
    }

    @Test
    @DisplayName("已处理的异常巡检不能重复处理")
    void handleRejectsAlreadyHandledInspection()
    {
        LabInspection inspection = new LabInspection();
        inspection.setInspectionId(5L);
        inspection.setResult("1");
        inspection.setHandleStatus("1");
        when(labInspectionMapper.selectLabInspectionById(5L)).thenReturn(inspection);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> labInspectionService.handleInspection(5L, "已处理", "admin"));
        assertTrue(exception.getMessage().contains("已处理"));
        verify(labInspectionMapper, never()).handleInspection(any(), any(), any());
    }
}
