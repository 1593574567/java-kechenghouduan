package com.ruoyi.ai.service.impl;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.ai.domain.ChatSessionBiz;
import com.ruoyi.ai.mapper.ChatSessionBizMapper;
import com.ruoyi.ai.service.IChatSessionBizService;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.service.ISysConfigService;

/**
 * AI 会话与业务对象绑定 服务层实现
 *
 * @author ruoyi-langchain4j course design
 */
@Service
public class ChatSessionBizServiceImpl implements IChatSessionBizService
{
    @Autowired
    private ChatSessionBizMapper chatSessionBizMapper;

    @Autowired
    private ISysConfigService sysConfigService;

    @Override
    public void bindSession(String sessionId, String clientId, Long agentId, String bizType, String bizId,
                            String bizLabel)
    {
        if (StringUtils.isBlank(sessionId) || StringUtils.isBlank(clientId) || agentId == null)
        {
            throw new ServiceException("会话参数不完整");
        }
        if (StringUtils.isBlank(bizType) || StringUtils.isBlank(bizId))
        {
            throw new ServiceException("业务对象参数不完整");
        }
        String normalizedType = bizType.trim();
        String normalizedId = bizId.trim();
        String normalizedLabel = StringUtils.isBlank(bizLabel) ? "" : bizLabel.trim();
        if (normalizedLabel.length() > 255)
        {
            normalizedLabel = normalizedLabel.substring(0, 255);
        }
        ChatSessionBiz existing = chatSessionBizMapper.selectBySessionId(sessionId);
        if (existing != null)
        {
            if (!existing.getClientId().equals(clientId)
                    || !existing.getAgentId().equals(agentId)
                    || !existing.getBizType().equals(normalizedType)
                    || !existing.getBizId().equals(normalizedId))
            {
                throw new ServiceException("该会话已绑定其他业务对象，请新建会话后再提问");
            }
            if (!StringUtils.equals(existing.getBizLabel(), normalizedLabel))
            {
                ChatSessionBiz update = new ChatSessionBiz();
                update.setSessionId(sessionId);
                update.setBizLabel(normalizedLabel);
                chatSessionBizMapper.updateChatSessionBiz(update);
            }
            return;
        }
        ChatSessionBiz sessionBiz = new ChatSessionBiz();
        sessionBiz.setSessionId(sessionId);
        sessionBiz.setClientId(clientId);
        sessionBiz.setAgentId(agentId);
        sessionBiz.setBizType(normalizedType);
        sessionBiz.setBizId(normalizedId);
        sessionBiz.setBizLabel(normalizedLabel);
        chatSessionBizMapper.insertChatSessionBiz(sessionBiz);
    }

    @Override
    public List<Map<String, String>> selectSessionListByBiz(String clientId, Long agentId, String bizType,
                                                            String bizId)
    {
        String value = sysConfigService.selectConfigByKey("ai.agent.sessionNum");
        Integer limit = null;
        if (StringUtils.isNotEmpty(value))
        {
            limit = Integer.valueOf(value);
        }
        List<Map<String, String>> result = chatSessionBizMapper.selectBizSessionList(clientId, agentId,
                bizType, bizId, limit);
        result.forEach(item -> {
            String title = item.get("title");
            if (StringUtils.isBlank(title))
            {
                title = "新对话";
            }
            if (title.length() > 12)
            {
                title = title.substring(0, 12) + "...";
            }
            item.put("title", title);
        });
        return result;
    }

    @Override
    public void deleteBySessionId(String sessionId)
    {
        if (StringUtils.isNotBlank(sessionId))
        {
            chatSessionBizMapper.deleteBySessionId(sessionId);
        }
    }
}
