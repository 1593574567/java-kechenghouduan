package com.ruoyi.ai.controller;

import cn.hutool.core.collection.CollUtil;
import com.ruoyi.ai.agent.AgentType;
import com.ruoyi.ai.controller.model.ChatReq;
import com.ruoyi.ai.domain.AgentMcpTool;
import com.ruoyi.ai.domain.AgentSkill;
import com.ruoyi.ai.domain.AgentTool;
import com.ruoyi.ai.domain.AIAgent;
import com.ruoyi.ai.service.*;
import com.ruoyi.ai.service.impl.AIAssistantExecutor;
import com.ruoyi.ai.util.DocumentParseClient;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.framework.config.ServerConfig;
import org.springframework.http.MediaType;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/ai-chat")
public class AIChatController extends ChatController {


    @Resource
    IAIAgentService aiAgentService;

    @Resource
    IAgentToolService agentToolService;

    @Resource
    IAgentSkillService agentSkillService;

    @Resource
    IAgentMcpService agentMcpService;

    @Resource
    private AIAssistantExecutor aiAssistantExecutor;

    @Resource
    private IChatSessionBizService chatSessionBizService;

    /** 业务页面内嵌 AI 助手支持的业务对象类型 */
    private static final Map<String, String> BIZ_TYPES = Map.of(
            "device", "设备台账",
            "borrow", "借用申请",
            "repair", "维修工单",
            "consumable", "耗材库存"
    );

    public AIChatController(IAIChatService aiChatService, ServerConfig serverConfig, DocumentParseClient documentParseClient, IAttachmentService attachmentService) {
        super(aiChatService, serverConfig, documentParseClient, attachmentService);
    }

    protected AgentType getAgentType(AIAgent aiAgent) {
        List<AgentTool> agentTools = agentToolService.selectAgentToolByAgentId(aiAgent.getId());
        List<AgentSkill> agentSkills = agentSkillService.selectAgentSkillByAgentId(aiAgent.getId());
        List<AgentMcpTool> agentMcpTools = agentMcpService.selectAgentMcpServiceByAgentId(aiAgent.getId());
        return CollUtil.isEmpty(agentTools) && CollUtil.isEmpty(agentSkills) && CollUtil.isEmpty(agentMcpTools) ? AgentType.simple : AgentType.service;
    }

    @PostMapping(produces = {MediaType.TEXT_EVENT_STREAM_VALUE})
    public Flux<String> aiChat(@RequestBody @Valid ChatReq chatReq) {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        AIAgent aiAgent = aiAgentService.selectAiAgentWithToolAndSkillById(chatReq.getAgentId());
        this.preCheck(aiAgent, chatReq);
        String bizType = StringUtils.trimToNull(chatReq.getBizType());
        String bizId = StringUtils.trimToNull(chatReq.getBizId());
        // aiAgent 来自 @Cacheable 缓存，请求级复制后再附加本次的登录用户和业务上下文，
        // 绝不直接修改缓存对象。
        AIAgent requestAgent = new AIAgent();
        BeanUtils.copyProperties(aiAgent, requestAgent);
        appendUserContext(requestAgent, loginUser);
        if (bizType != null || bizId != null) {
            if (bizType == null || bizId == null) {
                throw new ServiceException("业务对象参数不完整");
            }
            String bizTypeName = BIZ_TYPES.get(bizType);
            if (bizTypeName == null) {
                throw new ServiceException("不支持的业务对象类型：" + bizType);
            }
            // 会话与业务对象绑定，保证不同设备/工单的对话彼此隔离
            chatSessionBizService.bindSession(chatReq.getSessionId(), chatReq.getClientId(),
                    aiAgent.getId(), bizType, bizId, chatReq.getBizLabel());
            appendBizContext(requestAgent, chatReq, bizTypeName);
        }
        aiAgent = requestAgent;
        AgentType agentType = this.getAgentType(aiAgent);
        if (agentType == AgentType.simple) {
            return aiChatService.chat(aiAgent, chatReq.getPrompt(), chatReq.getClientId(),
                    chatReq.getSessionId(), chatReq.getAttachmentIds(), chatReq.isWebSearch());
        } else {
            return aiAssistantExecutor.chat(aiAgent, chatReq.getPrompt(), chatReq.getClientId(),
                    chatReq.getSessionId(), chatReq.getAttachmentIds(), chatReq.isWebSearch());
        }
    }

    @GetMapping("/agent-info/{visitId}")
    public AjaxResult agentInfo(@PathVariable("visitId") String visitId) {
        return success(aiAgentService.selectByVisitId("/ai-chat/" + visitId));
    }

    @PostMapping("/create-session/{clientId}")
    public AjaxResult createSession(@PathVariable("clientId") String clientId) {
        return AjaxResult.success("success", aiChatService.createSession(clientId));
    }

    @GetMapping("/list-chat-session/{clientId}/{agentId}")
    public AjaxResult listChatSession(@PathVariable("clientId") String clientId, @PathVariable("agentId") Long agentId) {
        return success(aiChatService.listClientSession(clientId, agentId));
    }

    /**
     * 按业务对象查询会话列表，例如某个设备/维修工单下的历史对话。
     */
    @GetMapping("/list-biz-session/{clientId}/{agentId}")
    public AjaxResult listBizChatSession(@PathVariable("clientId") String clientId,
                                        @PathVariable("agentId") Long agentId,
                                        @RequestParam(value = "bizType", required = false) String bizType,
                                        @RequestParam(value = "bizId", required = false) String bizId) {
        if (StringUtils.isBlank(bizType) || StringUtils.isBlank(bizId)) {
            return success(aiChatService.listClientSession(clientId, agentId));
        }
        return success(chatSessionBizService.selectSessionListByBiz(clientId, agentId, bizType.trim(), bizId.trim()));
    }

    /**
     * 分页查询聊天历史：前端使用 pageNum / pageSize，pageNum=1 时取时间最近的一页，
     * 后续 pageNum++ 往前翻更早的历史。配合前端 "向上滚动加载更多" 场景。
     */
    @GetMapping("/list-chat-message/{sessionId}/{agentId}")
    public TableDataInfo listChatHistory(@PathVariable("sessionId") String sessionId,
                                         @PathVariable("agentId") Long agentId) {
        startPage();
        return getDataTable(aiChatService.listAgentChatMessageBySessionIdOrderDesc(sessionId, agentId));
    }

    @DeleteMapping("/delete-session/{sessionId}")
    public AjaxResult deleteSession(@PathVariable("sessionId") String sessionId) {
        aiChatService.deleteSession(sessionId);
        return success();
    }

    @PostMapping("/attach-file")
    public AjaxResult attachChatFile(MultipartFile file) {
        return this.uploadFile(file);
    }

    /**
     * 将当前业务对象标识追加到智能体的 system prompt（仅在本次请求内存中生效，不落库）。
     */
    private void appendBizContext(AIAgent aiAgent, ChatReq chatReq, String bizTypeName) {
        String label = StringUtils.defaultString(chatReq.getBizLabel());
        if (label.length() > 200) {
            label = label.substring(0, 200);
        }
        StringBuilder context = new StringBuilder();
        context.append("\n\n[当前业务对象]\n")
                .append("用户当前正在查看的业务对象类型：").append(bizTypeName)
                .append("（").append(chatReq.getBizType().trim()).append("），对象ID：")
                .append(chatReq.getBizId().trim());
        if (StringUtils.isNotBlank(label)) {
            context.append("，对象标识：").append(label);
        }
        context.append("。\n")
                .append("请围绕该业务对象回答，不要混入其他业务对象的信息。")
                .append("涉及设备状态、库存、工单进度、借用进度等实时数据时，必须调用可用工具查询数据库，不得猜测；")
                .append("需要创建工单等写操作时也必须调用工具。")
                .append("调用工具时请使用对象标识中的编号/单号（例如 DEV-001、RP...、BR...、CON-...）作为参数。\n");
        String systemMessage = aiAgent.getSystemMessage();
        aiAgent.setSystemMessage((systemMessage == null ? "" : systemMessage) + context);
    }

    /**
     * 把当前登录账号写入本次请求的 system prompt，让模型知道是谁在发起操作。
     * 真正的权限边界由 JToolProvider 按该账号权限过滤工具、并在工具执行时再校验；
     * 这里只提供身份上下文，不能替代后端权限校验。
     */
    private void appendUserContext(AIAgent aiAgent, LoginUser loginUser) {
        String nickname = loginUser.getUser() == null ? loginUser.getUsername() : loginUser.getUser().getNickName();
        StringBuilder roles = new StringBuilder();
        if (loginUser.getUser() != null && loginUser.getUser().getRoles() != null) {
            for (SysRole role : loginUser.getUser().getRoles()) {
                if (StringUtils.isNotBlank(role.getRoleName())) {
                    if (roles.length() > 0) {
                        roles.append("、");
                    }
                    roles.append(role.getRoleName());
                }
            }
        }
        String systemMessage = aiAgent.getSystemMessage();
        aiAgent.setSystemMessage((systemMessage == null ? "" : systemMessage)
                + "\n\n[当前登录用户]\n账号：" + loginUser.getUsername()
                + "；姓名：" + StringUtils.defaultString(nickname, loginUser.getUsername())
                + "；角色：" + (roles.length() == 0 ? "未分配" : roles) + "。\n"
                + "只能使用系统为该登录账号启用的工具；如果用户要求的功能不可用，说明当前账号没有相应权限，不要绕过权限操作。");
    }
}
