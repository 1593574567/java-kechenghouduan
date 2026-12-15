package com.ruoyi.ai.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.ai.domain.ChatSessionBiz;

/**
 * AI 会话与业务对象绑定 数据层
 *
 * @author ruoyi-langchain4j course design
 */
public interface ChatSessionBizMapper
{
    ChatSessionBiz selectBySessionId(@Param("sessionId") String sessionId);

    int insertChatSessionBiz(ChatSessionBiz sessionBiz);

    int updateChatSessionBiz(ChatSessionBiz sessionBiz);

    int deleteBySessionId(@Param("sessionId") String sessionId);

    /** 按客户端、智能体、业务对象查询会话列表（含会话首条用户消息作为标题） */
    List<Map<String, String>> selectBizSessionList(@Param("clientId") String clientId,
                                                   @Param("agentId") Long agentId,
                                                   @Param("bizType") String bizType,
                                                   @Param("bizId") String bizId,
                                                   @Param("limit") Integer limit);
}
