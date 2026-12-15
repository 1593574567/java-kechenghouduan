-- ============================================================
-- 实验室设备借用与维修管理 业务表（课程设计）
-- 模块：设备台账 / 借用管理 / 维修工单 / 耗材库存
-- ============================================================

drop table if exists lab_consumable_record;
drop table if exists lab_consumable;
drop table if exists lab_repair;
drop table if exists lab_borrow;
drop table if exists lab_device;

-- ----------------------------
-- 1. 设备台账表
-- ----------------------------
create table lab_device
(
    device_id     bigint       not null auto_increment comment '设备ID',
    device_code   varchar(50)  not null comment '设备编号',
    device_name   varchar(100) not null comment '设备名称',
    device_type   varchar(10)  default '0' comment '设备类型（字典 lab_device_type）',
    model         varchar(100) default '' comment '型号',
    spec          varchar(200) default '' comment '规格参数',
    location      varchar(100) default '' comment '存放位置',
    status        char(1)      not null default '0' comment '设备状态（0在库 1借出 2维修中 3报废）',
    keeper        varchar(50)  default '' comment '保管人',
    purchase_date date         default null comment '购入日期',
    remark        varchar(500) default null comment '备注',
    create_by     varchar(64)  default '' comment '创建者',
    create_time   datetime     default null comment '创建时间',
    update_by     varchar(64)  default '' comment '更新者',
    update_time   datetime     default null comment '更新时间',
    primary key (device_id),
    unique key uk_lab_device_code (device_code),
    key idx_lab_device_status (status)
) engine = innodb
  auto_increment = 1
  comment = '实验室设备台账表';

-- ----------------------------
-- 2. 设备借用申请表
-- ----------------------------
create table lab_borrow
(
    borrow_id      bigint       not null auto_increment comment '借用申请ID',
    apply_no       varchar(50)  not null comment '申请单号',
    device_id      bigint       not null comment '设备ID',
    applicant_id   bigint       not null comment '申请人ID（sys_user.user_id）',
    applicant_name varchar(50)  default '' comment '申请人姓名',
    borrow_reason  varchar(500) not null comment '借用事由',
    start_time     datetime     default null comment '预计借出时间',
    end_time       datetime     default null comment '预计归还时间',
    status         char(1)      not null default '0' comment '状态（0待审批 1已批准 2已借出 3已归还 4已驳回 5已取消）',
    approve_by     varchar(64)  default '' comment '审批人',
    approve_time   datetime     default null comment '审批时间',
    approve_remark varchar(500) default '' comment '审批意见',
    return_time    datetime     default null comment '实际归还时间',
    remark         varchar(500) default null comment '备注',
    create_by      varchar(64)  default '' comment '创建者',
    create_time    datetime     default null comment '创建时间',
    update_by      varchar(64)  default '' comment '更新者',
    update_time    datetime     default null comment '更新时间',
    primary key (borrow_id),
    unique key uk_lab_borrow_apply_no (apply_no),
    key idx_lab_borrow_device (device_id),
    key idx_lab_borrow_applicant (applicant_id),
    key idx_lab_borrow_status (status)
) engine = innodb
  auto_increment = 1
  comment = '实验室设备借用申请表';

-- ----------------------------
-- 3. 设备维修工单表
-- ----------------------------
create table lab_repair
(
    repair_id     bigint        not null auto_increment comment '维修工单ID',
    repair_no     varchar(50)   not null comment '维修单号',
    device_id     bigint        not null comment '设备ID',
    reporter_id   bigint        default null comment '报修人ID（sys_user.user_id）',
    reporter_name varchar(50)   default '' comment '报修人姓名',
    fault_desc    varchar(1000) not null comment '故障描述',
    fault_level   char(1)       not null default '1' comment '故障等级（1一般 2严重 3紧急）',
    status        char(1)       not null default '0' comment '状态（0待派单 1维修中 2待验收 3已完成 4已取消）',
    assignee      varchar(50)   default '' comment '维修人账号（sys_user.user_name）',
    assign_time   datetime      default null comment '派单时间',
    repair_result varchar(1000) default '' comment '维修结果',
    finish_time   datetime      default null comment '维修完成时间',
    accept_time   datetime      default null comment '验收时间',
    accept_remark varchar(500)  default '' comment '验收意见',
    remark        varchar(500)  default null comment '备注',
    create_by     varchar(64)   default '' comment '创建者',
    create_time   datetime      default null comment '创建时间',
    update_by     varchar(64)   default '' comment '更新者',
    update_time   datetime      default null comment '更新时间',
    primary key (repair_id),
    unique key uk_lab_repair_no (repair_no),
    key idx_lab_repair_device (device_id),
    key idx_lab_repair_reporter (reporter_id),
    key idx_lab_repair_assignee (assignee),
    key idx_lab_repair_status (status)
) engine = innodb
  auto_increment = 1
  comment = '实验室设备维修工单表';

-- ----------------------------
-- 4. 耗材库存表
-- ----------------------------
create table lab_consumable
(
    consumable_id   bigint       not null auto_increment comment '耗材ID',
    consumable_code varchar(50)  not null comment '耗材编号',
    consumable_name varchar(100) not null comment '耗材名称',
    category        varchar(50)  default '' comment '耗材分类',
    spec            varchar(100) default '' comment '规格',
    unit            varchar(20)  default '个' comment '单位',
    stock           int          not null default 0 comment '当前库存',
    min_stock       int          not null default 0 comment '最低库存预警值',
    location        varchar(100) default '' comment '存放位置',
    remark          varchar(500) default null comment '备注',
    create_by       varchar(64)  default '' comment '创建者',
    create_time     datetime     default null comment '创建时间',
    update_by       varchar(64)  default '' comment '更新者',
    update_time     datetime     default null comment '更新时间',
    primary key (consumable_id),
    unique key uk_lab_consumable_code (consumable_code),
    key idx_lab_consumable_name (consumable_name)
) engine = innodb
  auto_increment = 1
  comment = '实验室耗材库存表';

-- ----------------------------
-- 5. 耗材出入库记录表
-- ----------------------------
create table lab_consumable_record
(
    record_id      bigint       not null auto_increment comment '记录ID',
    consumable_id  bigint       not null comment '耗材ID',
    record_type    char(1)      not null comment '类型（1入库 2出库）',
    quantity       int          not null comment '数量',
    operator_name  varchar(50)  default '' comment '操作人',
    record_time    datetime     default null comment '操作时间',
    remark         varchar(500) default null comment '备注',
    create_by      varchar(64)  default '' comment '创建者',
    create_time    datetime     default null comment '创建时间',
    primary key (record_id),
    key idx_lab_record_consumable (consumable_id),
    key idx_lab_record_time (record_time)
) engine = innodb
  auto_increment = 1
  comment = '实验室耗材出入库记录表';
