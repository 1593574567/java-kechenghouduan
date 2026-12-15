-- ============================================================
-- 实验室业务页面 AI 助手：会话与业务对象绑定 + 智能体配置参数
-- ============================================================

create table if not exists ai_chat_session_biz
(
    session_id  varchar(100) not null comment '会话ID（chat_message.session_id）',
    client_id   varchar(100) not null comment '客户端ID',
    agent_id    bigint unsigned not null comment '智能体ID',
    biz_type    varchar(30)  not null comment '业务类型：device/borrow/repair/consumable',
    biz_id      varchar(64)  not null comment '业务对象ID',
    biz_label   varchar(255) default '' comment '业务对象标识（编号/单号等）',
    create_time datetime     default null comment '创建时间',
    update_time datetime     default null comment '更新时间',
    primary key (session_id),
    key idx_ai_chat_session_biz_biz (biz_type, biz_id),
    key idx_ai_chat_session_biz_client_agent (client_id, agent_id)
) engine = innodb
  comment = 'AI会话与业务对象绑定表';

-- 业务页面内嵌 AI 助手默认使用的智能体名称，可在【系统管理 → 参数设置】中修改
INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '实验室AI助手智能体名称', 'lab.ai.agent.name', '实验室设备助手', 'N', 'admin', sysdate(),
       '实验室业务页面内嵌AI助手默认使用的智能体名称'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'lab.ai.agent.name');
