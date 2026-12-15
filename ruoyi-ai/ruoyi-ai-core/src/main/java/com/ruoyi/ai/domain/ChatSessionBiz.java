package com.ruoyi.ai.domain;

import java.util.Date;

/**
 * AI 会话与业务对象绑定对象 ai_chat_session_biz
 *
 * 一个会话只能绑定一个业务对象，用于“针对当前设备/借用申请/维修工单/耗材对话”
 * 以及业务页面内嵌 AI 助手的会话隔离。
 *
 * @author ruoyi-langchain4j course design
 */
public class ChatSessionBiz
{
    private static final long serialVersionUID = 1L;

    /** 会话ID（chat_message.session_id） */
    private String sessionId;

    /** 客户端ID */
    private String clientId;

    /** 智能体ID */
    private Long agentId;

    /** 业务对象类型：device / borrow / repair / consumable */
    private String bizType;

    /** 业务对象ID */
    private String bizId;

    /** 业务对象标识（设备编号、单号等） */
    private String bizLabel;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

    public String getSessionId()
    {
        return sessionId;
    }

    public void setSessionId(String sessionId)
    {
        this.sessionId = sessionId;
    }

    public String getClientId()
    {
        return clientId;
    }

    public void setClientId(String clientId)
    {
        this.clientId = clientId;
    }

    public Long getAgentId()
    {
        return agentId;
    }

    public void setAgentId(Long agentId)
    {
        this.agentId = agentId;
    }

    public String getBizType()
    {
        return bizType;
    }

    public void setBizType(String bizType)
    {
        this.bizType = bizType;
    }

    public String getBizId()
    {
        return bizId;
    }

    public void setBizId(String bizId)
    {
        this.bizId = bizId;
    }

    public String getBizLabel()
    {
        return bizLabel;
    }

    public void setBizLabel(String bizLabel)
    {
        this.bizLabel = bizLabel;
    }

    public Date getCreateTime()
    {
        return createTime;
    }

    public void setCreateTime(Date createTime)
    {
        this.createTime = createTime;
    }

    public Date getUpdateTime()
    {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime)
    {
        this.updateTime = updateTime;
    }
}
