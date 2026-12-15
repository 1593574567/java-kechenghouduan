-- ============================================================
-- 实验室设备借用与维修管理：初始化演示数据
-- ============================================================

-- ----------------------------
-- 设备台账（10 台）
-- 备注：DEV-005 借出中；DEV-008/DEV-009 维修中/待验收；DEV-010 报废
-- ----------------------------
insert into lab_device (device_code, device_name, device_type, model, spec, location, status, keeper, purchase_date, remark, create_by, create_time)
values
    ('DEV-001', '数字示波器', '0', 'Tektronix TBS1102C', '100MHz 双通道', '实验楼A301', '0', '王老师', '2024-03-15', '电子技术实验常用设备', 'admin', sysdate()),
    ('DEV-002', '函数信号发生器', '0', 'RIGOL DG1022Z', '25MHz 双通道', '实验楼A301', '0', '王老师', '2024-03-15', '', 'admin', sysdate()),
    ('DEV-003', '数字万用表', '1', 'FLUKE 17B+', '真有效值', '实验楼A302', '0', '李老师', '2023-09-01', '', 'admin', sysdate()),
    ('DEV-004', '电子天平', '0', 'Sartorius BSA224S', '量程220g 精度0.1mg', '实验楼B201', '0', '赵老师', '2024-06-20', '精密称量，需水平放置', 'admin', sysdate()),
    ('DEV-005', '高速离心机', '0', 'Eppendorf 5424', '最高转速15000rpm', '实验楼B202', '1', '赵老师', '2024-06-20', '当前借出中', 'admin', sysdate()),
    ('DEV-006', '生物显微镜', '0', 'Olympus CX23', '40X-1000X', '实验楼B203', '0', '李老师', '2022-11-10', '', 'admin', sysdate()),
    ('DEV-007', '恒温培养箱', '0', '上海一恒 DHP-9052', '室温+5~65℃', '实验楼B204', '0', '赵老师', '2023-04-18', '', 'admin', sysdate()),
    ('DEV-008', '超净工作台', '1', '苏净 SW-CJ-1FD', '单人单面', '实验楼B205', '2', '李老师', '2023-08-25', '维修中', 'admin', sysdate()),
    ('DEV-009', '纯水机', '1', 'Milli-Q Direct 8', '产水电阻率18.2MΩ·cm', '实验楼B206', '2', '赵老师', '2022-05-06', '待验收', 'admin', sysdate()),
    ('DEV-010', '直流电子负载', '0', 'ITECH IT8511+', '150V/30A/150W', '实验楼A303', '3', '王老师', '2018-03-12', '已达报废年限', 'admin', sysdate());

-- ----------------------------
-- 耗材库存（5 种，CON-002 / CON-005 低于预警值）
-- ----------------------------
insert into lab_consumable (consumable_code, consumable_name, category, spec, unit, stock, min_stock, location, remark, create_by, create_time)
values
    ('CON-001', '一次性移液枪头', '实验耗材', '1000μL', '盒', 25, 10, '实验楼B207', '', 'admin', sysdate()),
    ('CON-002', '纯水机预处理滤芯', '备件耗材', 'PP棉 5μm', '个', 3, 5, '实验楼B207', '低库存预警', 'admin', sysdate()),
    ('CON-003', '玻璃保险丝', '备件耗材', '250V 5A', '个', 50, 20, '实验楼A304', '', 'admin', sysdate()),
    ('CON-004', '进样小瓶', '实验耗材', '2mL 螺口', '盒', 12, 5, '实验楼B207', '', 'admin', sysdate()),
    ('CON-005', '无尘擦拭布', '清洁耗材', '9×9英寸', '包', 2, 10, '实验楼B207', '低库存预警', 'admin', sysdate());

insert into lab_consumable_record (consumable_id, record_type, quantity, operator_name, record_time, remark, create_by, create_time)
select consumable_id, '1', 30, 'admin', '2026-11-01 09:00:00', '期初入库', 'admin', sysdate() from lab_consumable where consumable_code = 'CON-001';
insert into lab_consumable_record (consumable_id, record_type, quantity, operator_name, record_time, remark, create_by, create_time)
select consumable_id, '2', 5, 'admin', '2026-12-02 10:20:00', '实验课领用', 'admin', sysdate() from lab_consumable where consumable_code = 'CON-001';
insert into lab_consumable_record (consumable_id, record_type, quantity, operator_name, record_time, remark, create_by, create_time)
select consumable_id, '1', 5, 'admin', '2026-11-01 09:00:00', '期初入库', 'admin', sysdate() from lab_consumable where consumable_code = 'CON-002';
insert into lab_consumable_record (consumable_id, record_type, quantity, operator_name, record_time, remark, create_by, create_time)
select consumable_id, '2', 2, 'admin', '2026-12-12 15:30:00', '维修纯水机更换', 'admin', sysdate() from lab_consumable where consumable_code = 'CON-002';
insert into lab_consumable_record (consumable_id, record_type, quantity, operator_name, record_time, remark, create_by, create_time)
select consumable_id, '1', 60, 'admin', '2026-11-01 09:00:00', '期初入库', 'admin', sysdate() from lab_consumable where consumable_code = 'CON-003';
insert into lab_consumable_record (consumable_id, record_type, quantity, operator_name, record_time, remark, create_by, create_time)
select consumable_id, '2', 10, 'admin', '2026-11-20 14:00:00', '电路实验领用', 'admin', sysdate() from lab_consumable where consumable_code = 'CON-003';
insert into lab_consumable_record (consumable_id, record_type, quantity, operator_name, record_time, remark, create_by, create_time)
select consumable_id, '1', 20, 'admin', '2026-11-01 09:00:00', '期初入库', 'admin', sysdate() from lab_consumable where consumable_code = 'CON-004';
insert into lab_consumable_record (consumable_id, record_type, quantity, operator_name, record_time, remark, create_by, create_time)
select consumable_id, '2', 8, 'admin', '2026-12-05 11:10:00', '色谱实验领用', 'admin', sysdate() from lab_consumable where consumable_code = 'CON-004';
insert into lab_consumable_record (consumable_id, record_type, quantity, operator_name, record_time, remark, create_by, create_time)
select consumable_id, '1', 10, 'admin', '2026-11-01 09:00:00', '期初入库', 'admin', sysdate() from lab_consumable where consumable_code = 'CON-005';
insert into lab_consumable_record (consumable_id, record_type, quantity, operator_name, record_time, remark, create_by, create_time)
select consumable_id, '2', 8, 'admin', '2026-12-10 16:00:00', '实验室日常清洁', 'admin', sysdate() from lab_consumable where consumable_code = 'CON-005';

-- ----------------------------
-- 借用申请（覆盖 已归还 / 待审批 / 已批准 / 已借出 / 已驳回）
-- ----------------------------
insert into lab_borrow (apply_no, device_id, applicant_id, applicant_name, borrow_reason, start_time, end_time, status, approve_by, approve_time, approve_remark, return_time, create_by, create_time)
select 'BR202611010001', device_id, 100, '学生张三', '电子技术课程实验', '2026-11-02 09:00:00', '2026-11-03 17:00:00', '3', 'lab_admin', '2026-11-01 14:00:00', '同意', '2026-11-03 16:30:00', 'lab_stu', '2026-11-01 10:00:00' from lab_device where device_code = 'DEV-003';
insert into lab_borrow (apply_no, device_id, applicant_id, applicant_name, borrow_reason, start_time, end_time, status, create_by, create_time)
select 'BR202612010002', device_id, 100, '学生张三', '信号与系统实验', '2026-12-16 09:00:00', '2026-12-17 17:00:00', '0', 'lab_stu', '2026-12-01 09:00:00' from lab_device where device_code = 'DEV-002';
insert into lab_borrow (apply_no, device_id, applicant_id, applicant_name, borrow_reason, start_time, end_time, status, approve_by, approve_time, approve_remark, create_by, create_time)
select 'BR202612050003', device_id, 100, '学生张三', '分析化学称量实验', '2026-12-18 09:00:00', '2026-12-18 17:00:00', '1', 'lab_admin', '2026-12-05 10:00:00', '同意，请按时归还', 'lab_stu', '2026-12-05 08:30:00' from lab_device where device_code = 'DEV-004';
insert into lab_borrow (apply_no, device_id, applicant_id, applicant_name, borrow_reason, start_time, end_time, status, approve_by, approve_time, approve_remark, create_by, create_time)
select 'BR202612080004', device_id, 100, '学生张三', '生物化学实验', '2026-12-08 09:00:00', '2026-12-15 17:00:00', '2', 'lab_admin', '2026-12-08 09:30:00', '同意', 'lab_stu', '2026-12-08 08:00:00' from lab_device where device_code = 'DEV-005';
insert into lab_borrow (apply_no, device_id, applicant_id, applicant_name, borrow_reason, start_time, end_time, status, approve_by, approve_time, approve_remark, create_by, create_time)
select 'BR202612100005', device_id, 100, '学生张三', '临时借用', '2026-12-11 09:00:00', '2026-12-11 12:00:00', '4', 'lab_admin', '2026-12-10 11:00:00', '借用事由不充分', 'lab_stu', '2026-12-10 09:00:00' from lab_device where device_code = 'DEV-006';

-- ----------------------------
-- 维修工单（覆盖 已完成 / 待派单 / 维修中 / 待验收）
-- ----------------------------
insert into lab_repair (repair_no, device_id, reporter_id, reporter_name, fault_desc, fault_level, status, assignee, assign_time, repair_result, finish_time, accept_time, accept_remark, create_by, create_time)
select 'RP202611010001', device_id, 100, '学生张三', '目镜视野模糊，调焦后仍不清晰', '1', '3', 'lab_repair', '2026-11-01 10:30:00', '已清洁物镜并重新校准', '2026-11-01 15:00:00', '2026-11-02 09:00:00', '验收通过', 'lab_stu', '2026-11-01 10:00:00' from lab_device where device_code = 'DEV-006';
insert into lab_repair (repair_no, device_id, reporter_id, reporter_name, fault_desc, fault_level, status, create_by, create_time)
select 'RP202612010002', device_id, 100, '学生张三', '设定温度后箱体不升温，显示屏正常', '2', '0', 'lab_stu', '2026-12-01 09:00:00' from lab_device where device_code = 'DEV-007';
insert into lab_repair (repair_no, device_id, reporter_id, reporter_name, fault_desc, fault_level, status, assignee, assign_time, create_by, create_time)
select 'RP202612100003', device_id, 100, '学生张三', '风机异响，风速明显下降', '2', '1', 'lab_repair', '2026-12-10 09:00:00', 'lab_stu', '2026-12-10 08:30:00' from lab_device where device_code = 'DEV-008';
insert into lab_repair (repair_no, device_id, reporter_id, reporter_name, fault_desc, fault_level, status, assignee, assign_time, repair_result, finish_time, create_by, create_time)
select 'RP202612120004', device_id, 100, '学生张三', '出水流量小，滤芯报警', '1', '2', 'lab_repair', '2026-12-12 09:00:00', '更换预处理滤芯并冲洗管路', '2026-12-12 15:30:00', 'lab_stu', '2026-12-12 08:30:00' from lab_device where device_code = 'DEV-009';
