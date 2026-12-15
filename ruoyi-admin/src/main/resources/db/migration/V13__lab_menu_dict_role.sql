-- ============================================================
-- 实验室设备借用与维修管理：字典、菜单、角色、演示账号
-- 菜单ID规划：3000 实验室管理目录；3001~3005 页面；3011+ 按钮
-- 角色ID规划：100 实验室管理员；101 申请人；102 维修员
-- 演示账号：lab_admin / lab_stu / lab_repair，密码均为 admin123
-- ============================================================

-- ----------------------------
-- 字典类型与字典数据
-- ----------------------------
INSERT INTO sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
VALUES ('实验室设备状态', 'lab_device_status', '0', 'admin', sysdate(), '设备台账状态'),
       ('实验室设备类型', 'lab_device_type', '0', 'admin', sysdate(), '设备分类'),
       ('借用申请状态', 'lab_borrow_status', '0', 'admin', sysdate(), '设备借用流程状态'),
       ('维修工单状态', 'lab_repair_status', '0', 'admin', sysdate(), '设备维修流程状态'),
       ('故障等级', 'lab_fault_level', '0', 'admin', sysdate(), '设备故障紧急程度'),
       ('耗材出入库类型', 'lab_consumable_record_type', '0', 'admin', sysdate(), '耗材出入库类型');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, list_class, is_default, status, create_by, create_time, remark)
VALUES
    (1, '在库', '0', 'lab_device_status', 'primary', 'N', '0', 'admin', sysdate(), '设备在库，可借用'),
    (2, '借出', '1', 'lab_device_status', 'warning', 'N', '0', 'admin', sysdate(), '设备已借出'),
    (3, '维修中', '2', 'lab_device_status', 'danger', 'N', '0', 'admin', sysdate(), '设备维修中'),
    (4, '报废', '3', 'lab_device_status', 'info', 'N', '0', 'admin', sysdate(), '设备已报废'),
    (1, '仪器仪表', '0', 'lab_device_type', 'primary', 'N', '0', 'admin', sysdate(), '仪器仪表类设备'),
    (2, '通用设备', '1', 'lab_device_type', 'success', 'N', '0', 'admin', sysdate(), '通用设备'),
    (3, '其他', '2', 'lab_device_type', 'info', 'N', '0', 'admin', sysdate(), '其他设备'),
    (1, '待审批', '0', 'lab_borrow_status', 'warning', 'N', '0', 'admin', sysdate(), '等待实验室管理员审批'),
    (2, '已批准', '1', 'lab_borrow_status', 'primary', 'N', '0', 'admin', sysdate(), '审批通过，等待办理借出'),
    (3, '已借出', '2', 'lab_borrow_status', 'success', 'N', '0', 'admin', sysdate(), '设备已借出'),
    (4, '已归还', '3', 'lab_borrow_status', 'info', 'N', '0', 'admin', sysdate(), '设备已归还'),
    (5, '已驳回', '4', 'lab_borrow_status', 'danger', 'N', '0', 'admin', sysdate(), '审批驳回'),
    (6, '已取消', '5', 'lab_borrow_status', 'info', 'N', '0', 'admin', sysdate(), '申请人取消'),
    (1, '待派单', '0', 'lab_repair_status', 'warning', 'N', '0', 'admin', sysdate(), '等待管理员派单'),
    (2, '维修中', '1', 'lab_repair_status', 'primary', 'N', '0', 'admin', sysdate(), '维修人员处理中'),
    (3, '待验收', '2', 'lab_repair_status', 'success', 'N', '0', 'admin', sysdate(), '维修完成等待验收'),
    (4, '已完成', '3', 'lab_repair_status', 'info', 'N', '0', 'admin', sysdate(), '验收通过'),
    (5, '已取消', '4', 'lab_repair_status', 'info', 'N', '0', 'admin', sysdate(), '工单取消'),
    (1, '一般', '1', 'lab_fault_level', 'info', 'N', '0', 'admin', sysdate(), '不影响主要功能'),
    (2, '严重', '2', 'lab_fault_level', 'warning', 'N', '0', 'admin', sysdate(), '影响正常使用'),
    (3, '紧急', '3', 'lab_fault_level', 'danger', 'N', '0', 'admin', sysdate(), '存在安全风险'),
    (1, '入库', '1', 'lab_consumable_record_type', 'success', 'N', '0', 'admin', sysdate(), '耗材入库'),
    (2, '出库', '2', 'lab_consumable_record_type', 'warning', 'N', '0', 'admin', sysdate(), '耗材出库');

-- ----------------------------
-- 实验室管理菜单
-- ----------------------------
insert into sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible,
                      status, perms, icon, create_by, create_time, remark)
values (3000, '实验室管理', 0, 8, 'lab', null, 1, 0, 'M', '0', '0', '', 'education', 'admin', sysdate(),
        '实验室设备借用与维修管理目录');

insert into sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible,
                      status, perms, icon, create_by, create_time, remark)
values
    (3005, '实验室概览', 3000, 0, 'dashboard', 'lab/dashboard/index', 1, 0, 'C', '0', '0', 'lab:dashboard:list', 'chart', 'admin', sysdate(), '实验室统计概览'),
    (3001, '设备台账', 3000, 1, 'device', 'lab/device/index', 1, 0, 'C', '0', '0', 'lab:device:list', 'component', 'admin', sysdate(), '实验室设备台账'),
    (3002, '借用管理', 3000, 2, 'borrow', 'lab/borrow/index', 1, 0, 'C', '0', '0', 'lab:borrow:list', 'form', 'admin', sysdate(), '设备借用申请与审批'),
    (3003, '维修工单', 3000, 3, 'repair', 'lab/repair/index', 1, 0, 'C', '0', '0', 'lab:repair:list', 'build', 'admin', sysdate(), '设备维修工单'),
    (3004, '耗材库存', 3000, 4, 'consumable', 'lab/consumable/index', 1, 0, 'C', '0', '0', 'lab:consumable:list', 'shopping', 'admin', sysdate(), '实验室耗材库存');

-- 设备台账按钮
insert into sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
values
    (3011, '设备查询', 3001, 1, '#', '', 1, 0, 'F', '0', '0', 'lab:device:query', '#', 'admin', sysdate(), ''),
    (3012, '设备新增', 3001, 2, '#', '', 1, 0, 'F', '0', '0', 'lab:device:add', '#', 'admin', sysdate(), ''),
    (3013, '设备修改', 3001, 3, '#', '', 1, 0, 'F', '0', '0', 'lab:device:edit', '#', 'admin', sysdate(), ''),
    (3014, '设备删除', 3001, 4, '#', '', 1, 0, 'F', '0', '0', 'lab:device:remove', '#', 'admin', sysdate(), ''),
    (3015, '设备导出', 3001, 5, '#', '', 1, 0, 'F', '0', '0', 'lab:device:export', '#', 'admin', sysdate(), '');

-- 借用管理按钮
insert into sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
values
    (3021, '借用查询', 3002, 1, '#', '', 1, 0, 'F', '0', '0', 'lab:borrow:query', '#', 'admin', sysdate(), ''),
    (3022, '借用新增', 3002, 2, '#', '', 1, 0, 'F', '0', '0', 'lab:borrow:add', '#', 'admin', sysdate(), ''),
    (3023, '借用修改', 3002, 3, '#', '', 1, 0, 'F', '0', '0', 'lab:borrow:edit', '#', 'admin', sysdate(), ''),
    (3024, '借用删除', 3002, 4, '#', '', 1, 0, 'F', '0', '0', 'lab:borrow:remove', '#', 'admin', sysdate(), ''),
    (3025, '借用导出', 3002, 5, '#', '', 1, 0, 'F', '0', '0', 'lab:borrow:export', '#', 'admin', sysdate(), ''),
    (3026, '借用审批', 3002, 6, '#', '', 1, 0, 'F', '0', '0', 'lab:borrow:approve', '#', 'admin', sysdate(), ''),
    (3027, '办理借出', 3002, 7, '#', '', 1, 0, 'F', '0', '0', 'lab:borrow:issue', '#', 'admin', sysdate(), ''),
    (3028, '归还登记', 3002, 8, '#', '', 1, 0, 'F', '0', '0', 'lab:borrow:return', '#', 'admin', sysdate(), ''),
    (3029, '取消申请', 3002, 9, '#', '', 1, 0, 'F', '0', '0', 'lab:borrow:cancel', '#', 'admin', sysdate(), '');

-- 维修工单按钮
insert into sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
values
    (3031, '维修查询', 3003, 1, '#', '', 1, 0, 'F', '0', '0', 'lab:repair:query', '#', 'admin', sysdate(), ''),
    (3032, '维修新增', 3003, 2, '#', '', 1, 0, 'F', '0', '0', 'lab:repair:add', '#', 'admin', sysdate(), ''),
    (3033, '维修修改', 3003, 3, '#', '', 1, 0, 'F', '0', '0', 'lab:repair:edit', '#', 'admin', sysdate(), ''),
    (3034, '维修删除', 3003, 4, '#', '', 1, 0, 'F', '0', '0', 'lab:repair:remove', '#', 'admin', sysdate(), ''),
    (3035, '维修导出', 3003, 5, '#', '', 1, 0, 'F', '0', '0', 'lab:repair:export', '#', 'admin', sysdate(), ''),
    (3036, '维修派单', 3003, 6, '#', '', 1, 0, 'F', '0', '0', 'lab:repair:assign', '#', 'admin', sysdate(), ''),
    (3037, '完成维修', 3003, 7, '#', '', 1, 0, 'F', '0', '0', 'lab:repair:finish', '#', 'admin', sysdate(), ''),
    (3038, '维修验收', 3003, 8, '#', '', 1, 0, 'F', '0', '0', 'lab:repair:accept', '#', 'admin', sysdate(), ''),
    (3039, '维修取消', 3003, 9, '#', '', 1, 0, 'F', '0', '0', 'lab:repair:cancel', '#', 'admin', sysdate(), '');

-- 耗材库存按钮
insert into sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
values
    (3041, '耗材查询', 3004, 1, '#', '', 1, 0, 'F', '0', '0', 'lab:consumable:query', '#', 'admin', sysdate(), ''),
    (3042, '耗材新增', 3004, 2, '#', '', 1, 0, 'F', '0', '0', 'lab:consumable:add', '#', 'admin', sysdate(), ''),
    (3043, '耗材修改', 3004, 3, '#', '', 1, 0, 'F', '0', '0', 'lab:consumable:edit', '#', 'admin', sysdate(), ''),
    (3044, '耗材删除', 3004, 4, '#', '', 1, 0, 'F', '0', '0', 'lab:consumable:remove', '#', 'admin', sysdate(), ''),
    (3045, '耗材导出', 3004, 5, '#', '', 1, 0, 'F', '0', '0', 'lab:consumable:export', '#', 'admin', sysdate(), ''),
    (3046, '耗材入库', 3004, 6, '#', '', 1, 0, 'F', '0', '0', 'lab:consumable:in', '#', 'admin', sysdate(), ''),
    (3047, '耗材出库', 3004, 7, '#', '', 1, 0, 'F', '0', '0', 'lab:consumable:out', '#', 'admin', sysdate(), '');

-- ----------------------------
-- 角色（100 实验室管理员 / 101 申请人 / 102 维修员）
-- ----------------------------
insert into sys_role (role_id, role_name, role_key, role_sort, data_scope, menu_check_strictly, dept_check_strictly, status, del_flag, create_by, create_time, update_by, update_time, remark)
values
    (100, '实验室管理员', 'lab_admin', 3, 1, 1, 1, '0', '0', 'admin', sysdate(), '', null, '审批借用、办理借出、派单与验收'),
    (101, '申请人', 'lab_applicant', 4, 5, 1, 1, '0', '0', 'admin', sysdate(), '', null, '提交借用/报修，查看本人记录'),
    (102, '维修员', 'lab_repair', 5, 5, 1, 1, '0', '0', 'admin', sysdate(), '', null, '处理派给自己的维修工单');

-- 角色-菜单
insert into sys_role_menu (role_id, menu_id)
values
    -- 实验室管理员：实验室管理全部菜单与按钮
    (100, 3000), (100, 3001), (100, 3002), (100, 3003), (100, 3004), (100, 3005),
    (100, 3011), (100, 3012), (100, 3013), (100, 3014), (100, 3015),
    (100, 3021), (100, 3022), (100, 3023), (100, 3024), (100, 3025), (100, 3026), (100, 3027), (100, 3028), (100, 3029),
    (100, 3031), (100, 3032), (100, 3033), (100, 3034), (100, 3035), (100, 3036), (100, 3037), (100, 3038), (100, 3039),
    (100, 3041), (100, 3042), (100, 3043), (100, 3044), (100, 3045), (100, 3046), (100, 3047),
    -- 申请人：查看设备/耗材，提交借用、报修，归还/取消本人申请，验收本人报修
    (101, 3000), (101, 3001), (101, 3002), (101, 3003), (101, 3004), (101, 3005),
    (101, 3011),
    (101, 3021), (101, 3022), (101, 3028), (101, 3029),
    (101, 3031), (101, 3032), (101, 3038),
    (101, 3041),
    -- 维修员：查看设备与耗材，处理派给自己的维修工单
    (102, 3000), (102, 3001), (102, 3003), (102, 3004), (102, 3005),
    (102, 3011),
    (102, 3031), (102, 3037),
    (102, 3041);

-- ----------------------------
-- 演示账号（密码均为 admin123）
-- ----------------------------
insert into sys_user (user_id, dept_id, user_name, nick_name, user_type, email, phonenumber, sex, avatar, password, status,
                      del_flag, login_ip, login_date, pwd_update_date, create_by, create_time, update_by, update_time, remark)
values
    (100, 103, 'lab_stu', '学生张三', '00', 'lab_stu@example.com', '13800000001', '0', '',
     '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '', null, sysdate(), 'admin', sysdate(), '', null,
     '课程设计演示-申请人'),
    (101, 103, 'lab_admin', '实验室管理员', '00', 'lab_admin@example.com', '13800000002', '0', '',
     '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '', null, sysdate(), 'admin', sysdate(), '', null,
     '课程设计演示-实验室管理员'),
    (102, 103, 'lab_repair', '维修员李工', '00', 'lab_repair@example.com', '13800000003', '0', '',
     '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '', null, sysdate(), 'admin', sysdate(), '', null,
     '课程设计演示-维修员');

insert into sys_user_role (user_id, role_id)
values (100, 101), (101, 100), (102, 102);
