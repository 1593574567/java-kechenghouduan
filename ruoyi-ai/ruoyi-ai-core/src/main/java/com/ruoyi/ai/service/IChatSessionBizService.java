package com.ruoyi.ai.service;

import java.util.List;
import java.util.Map;

/**
 * AI 会话与业务对象绑定 服务层
 *
 * @author ruoyi-langchain4j course design
 */
public interface IChatSessionBizService
{
    /**
     * 将会话绑定到业务对象。已绑定同一对象时更新对象标识；已绑定其他对象时抛出异常。
     */
    void bindSession(String sessionId, String clientId, Long agentId, String bizType, String bizId, String bizLabel);

    /**
     * 查询某业务对象下的会话列表
     */
    List<Map<String, String>> selectSessionListByBiz(String clientId, Long agentId, String bizType, String bizId);

    /** 删除会话时清理绑定关系 */
    void deleteBySessionId(String sessionId);
}
