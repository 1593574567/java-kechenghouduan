-- 实验室设备巡检记录：新增表、菜单、按钮权限、角色授权与示例数据

create table if not exists lab_inspection (
    inspection_id   bigint unsigned not null auto_increment comment '巡检记录ID',
    inspection_no   varchar(50)     not null comment '巡检单号',
    device_id       bigint unsigned not null comment '设备ID',
    inspector       varchar(64)     not null comment '巡检人',
    inspect_time    datetime        not null comment '巡检时间',
    result          char(1)         not null default '0' comment '巡检结果：0正常 1异常',
    issue_desc      varchar(500)             default null comment '异常描述',
    handle_status   char(1)         not null default '0' comment '处理状态：0待处理 1已处理',
    handle_remark   varchar(500)             default null comment '处理说明',
    handle_by       varchar(64)              default null comment '处理人账号',
    handle_time     datetime                 default null comment '处理时间',
    remark          varchar(500)             default null comment '备注',
    create_by       varchar(64)              default '' comment '创建者',
    create_time     datetime                 default null comment '创建时间',
    update_by       varchar(64)              default '' comment '更新者',
    update_time     datetime                 default null comment '更新时间',
    primary key (inspection_id),
    unique key uk_lab_inspection_no (inspection_no),
    key idx_lab_inspection_device (device_id),
    key idx_lab_inspection_time (inspect_time),
    key idx_lab_inspection_handle (result, handle_status)
) engine=InnoDB default charset=utf8mb4 comment='实验室设备巡检记录';

-- 设备巡检菜单（实验室管理目录 3000 下）
insert into sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
values (3006, '设备巡检', 3000, 5, 'inspection', 'lab/inspection/index', 1, 0, 'C', '0', '0', 'lab:inspection:list', 'clipboard', 'admin', sysdate(), '实验室设备巡检记录与异常处理');

-- 设备巡检按钮权限
insert into sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
values
    (3051, '巡检查询', 3006, 1, '#', '', 1, 0, 'F', '0', '0', 'lab:inspection:query', '#', 'admin', sysdate(), ''),
    (3052, '巡检新增', 3006, 2, '#', '', 1, 0, 'F', '0', '0', 'lab:inspection:add', '#', 'admin', sysdate(), ''),
    (3053, '巡检修改', 3006, 3, '#', '', 1, 0, 'F', '0', '0', 'lab:inspection:edit', '#', 'admin', sysdate(), ''),
    (3054, '巡检删除', 3006, 4, '#', '', 1, 0, 'F', '0', '0', 'lab:inspection:remove', '#', 'admin', sysdate(), ''),
    (3055, '巡检导出', 3006, 5, '#', '', 1, 0, 'F', '0', '0', 'lab:inspection:export', '#', 'admin', sysdate(), ''),
    (3056, '异常处理', 3006, 6, '#', '', 1, 0, 'F', '0', '0', 'lab:inspection:handle', '#', 'admin', sysdate(), '');

-- 角色授权：实验室管理员可维护和导出；申请人、维修员只读查看
insert into sys_role_menu (role_id, menu_id)
values
    (100, 3006), (100, 3051), (100, 3052), (100, 3053), (100, 3054), (100, 3055), (100, 3056),
    (101, 3006), (101, 3051),
    (102, 3006), (102, 3051);

-- 示例巡检数据
insert into lab_inspection (inspection_no, device_id, inspector, inspect_time, result, issue_desc, handle_status, remark, create_by, create_time)
values
    ('XJ2026121500001', 1, '实验室管理员', '2026-12-15 09:00:00', '0', '', '1', '常规巡检，设备状态正常', 'admin', sysdate()),
    ('XJ2026121800001', 4, '实验室管理员', '2026-12-18 10:30:00', '1', '称量时读数漂移，疑似水平未调平', '0', '待管理员处理', 'admin', sysdate());
