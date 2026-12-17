package com.ruoyi.ai.tool;

import cn.hutool.core.collection.CollUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.ai.config.AiConfig;
import com.ruoyi.ai.domain.*;
import com.ruoyi.ai.service.IAgentMcpService;
import com.ruoyi.ai.service.LangChain4jService;
import com.ruoyi.ai.util.SimplePythonFuncParser;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DictUtils;
import com.ruoyi.common.utils.spring.SpringUtils;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.agent.tool.ToolSpecifications;
import dev.langchain4j.internal.JsonSchemaElementJsonUtils;
import dev.langchain4j.mcp.McpToolExecutor;
import dev.langchain4j.mcp.client.DefaultMcpClient;
import dev.langchain4j.mcp.client.McpClient;
import dev.langchain4j.mcp.client.transport.McpTransport;
import dev.langchain4j.model.chat.request.json.JsonObjectSchema;
import dev.langchain4j.service.tool.*;
import dev.langchain4j.skills.DefaultSkill;
import dev.langchain4j.skills.Skill;
import dev.langchain4j.skills.Skills;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
public class JToolProvider implements ToolProvider {

    private final AIAgent aiAgent;

    private final boolean enableFlowTool;

    /** 发起本次 AI 请求的登录用户；工具线程通过它恢复安全上下文并做权限过滤。 */
    private final LoginUser loginUser;

    public JToolProvider(AIAgent aiAgent, boolean enableFlowTool) {
        this(aiAgent, enableFlowTool, resolveLoginUser());
    }

    public JToolProvider(AIAgent aiAgent, boolean enableFlowTool, LoginUser loginUser) {
        this.aiAgent = aiAgent;
        this.enableFlowTool = enableFlowTool;
        this.loginUser = loginUser;
    }

    private static LoginUser resolveLoginUser() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof LoginUser) {
                return (LoginUser) authentication.getPrincipal();
            }
        } catch (Exception ignored) {
            // AI 也可能在非 Web 线程中构建（如定时任务/内部调用），此时没有登录用户。
        }
        return null;
    }

    @Override
    public ToolProviderResult provideTools(ToolProviderRequest request) {
        ObjectMapper objectMapper = SpringUtils.getBean(ObjectMapper.class);
        AiConfig aiConfig = SpringUtils.getBean(AiConfig.class);
        List<AgentTool> agentTools = aiAgent.getAgentTools();
        List<AgentSkill> agentSkills = aiAgent.getAgentSkills();
        List<AgentMcpTool> agentMcpTools = aiAgent.getAgentMcpTools();
        Map<ToolSpecification, ToolExecutor> toolsProvider = new LinkedHashMap<>();
        Map<String, String> toolPermissions = new LinkedHashMap<>();
        String sandboxDict = DictUtils.getDictValue("ai_tool_type", "sandbox");
        String builtinDict = DictUtils.getDictValue("ai_tool_type", "builtin");
        for (AgentTool tool : agentTools) {
            // 处理sandbox类型tool
            if (tool.getToolType().equals(sandboxDict)) {
                SandboxToolExecutor sandboxToolExecutor = new SandboxToolExecutor(tool);
                ToolSpecification.Builder builder = ToolSpecification.builder()
                        .name(tool.getToolName())
                        .description(tool.getDescription());

                String parameters = tool.getParameters();
                List<SimplePythonFuncParser.Param> paramList = null;
                try {
                    paramList = objectMapper.readValue(
                            parameters,
                            new TypeReference<>() {
                            }
                    );
                } catch (JsonProcessingException ignored) {
                }
                if (paramList != null) {
                    JsonObjectSchema.Builder paramBuilder = JsonObjectSchema.builder();
                    for (SimplePythonFuncParser.Param param : paramList) {
                        if ("str".equals(param.getType())) {
                            paramBuilder.addStringProperty(param.getName());
                        } else if ("int".equals(param.getType())) {
                            paramBuilder.addIntegerProperty(param.getName());
                        } else if ("bool".equals(param.getType())) {
                            paramBuilder.addBooleanProperty(param.getName());
                        } else if ("float".equals(param.getType())) {
                            paramBuilder.addNumberProperty(param.getName());
                        } else {
                            paramBuilder.addStringProperty(param.getName());
                        }
                    }
                    builder.parameters(paramBuilder.build());
                }
                ToolSpecification toolSpecification = builder.build();
                toolsProvider.put(toolSpecification, sandboxToolExecutor);
            }
            // 处理内置java类型tool
            else if (tool.getToolType().equals(builtinDict)) {
                String clazz = tool.getClazz();
                Object obj = null;
                try {
                    Class<?> aClass = Class.forName(clazz);
                    obj = aClass.getDeclaredConstructor().newInstance();
                    for (Method method : aClass.getDeclaredMethods()) {
                        if (method.isAnnotationPresent(Tool.class)) {
                            ToolPermission permission = method.getAnnotation(ToolPermission.class);
                            if (permission != null && !hasPermission(permission.value())) {
                                log.debug("当前登录用户 {} 无权限 {}，跳过工具 {}", currentUsername(), permission.value(), method.getName());
                                continue;
                            }
                            DefaultToolExecutor defaultToolExecutor = new DefaultToolExecutor(obj, method);
                            ToolSpecification toolSpecification = ToolSpecifications.toolSpecificationFrom(method);
                            if (permission != null) {
                                toolPermissions.put(toolSpecification.name(), permission.value());
                            }
                            toolsProvider.put(toolSpecification, defaultToolExecutor);
                        }
                    }
                } catch (ClassNotFoundException | NoSuchMethodException | InvocationTargetException |
                         InstantiationException | IllegalAccessException e) {
                    log.error(e.getMessage(), e);
                    throw new ServiceException("初始化AgentTool方法失败");
                }

            } else {
                throw new IllegalArgumentException("not support tool type: " + tool.getToolType());
            }
        }
        // 处理agent flow tool
        if (enableFlowTool) {
            FlowTool flowTool = new FlowTool();
            for (Method method : flowTool.getClass().getDeclaredMethods()) {
                if (method.isAnnotationPresent(Tool.class)) {
                    DefaultToolExecutor defaultToolExecutor = new DefaultToolExecutor(flowTool, method);
                    ToolSpecification toolSpecification = ToolSpecifications.toolSpecificationFrom(method);
                    toolsProvider.put(toolSpecification, defaultToolExecutor);
                }
            }
        }
        // 处理skill
        if (CollUtil.isNotEmpty(agentSkills)) {
            List<DefaultSkill> list = agentSkills.stream().map(agentSkill -> Skill.builder()
                    .name(agentSkill.getSkillName())
                    .description(agentSkill.getSkillName())
                    .content(agentSkill.getSkillContent())
                    .build()).toList();
            Skills skills = Skills.from(list);
            ToolProvider toolProvider = skills.toolProvider();
            ToolProviderResult toolProviderResult = toolProvider.provideTools(request);
            for (AiServiceTool aiServiceTool : toolProviderResult.aiServiceTools()) {
                toolsProvider.put(aiServiceTool.toolSpecification(), aiServiceTool.toolExecutor());
            }
        }
        // 处理MCP tool
        if (CollUtil.isNotEmpty(agentMcpTools)) {
            IAgentMcpService mcpService = SpringUtils.getBean(IAgentMcpService.class);
            LangChain4jService langChain4jService = SpringUtils.getBean(LangChain4jService.class);
            Set<Long> mcpServiceIds = agentMcpTools.stream().map(AgentMcpTool::getPid).collect(Collectors.toSet());
            List<AgentMcpService> mcpServices = mcpService.selectAgentMcpServiceByIds(mcpServiceIds.toArray(Long[]::new));
            Map<Long, McpClient> mcpClientMap = new LinkedHashMap<>();
            for (AgentMcpService service : mcpServices) {
                McpTransport mcpTransport = langChain4jService.getMcpTransport(service.getMcpUrl(), service.getMcpTransport(), service.getAuthToken());
                DefaultMcpClient client = DefaultMcpClient.builder()
                        .transport(mcpTransport)
                        .toolExecutionTimeout(aiConfig.getMcp().getTimeout())
                        .build();
                mcpClientMap.put(service.getId(), client);
            }
            for (AgentMcpTool agentMcpTool : agentMcpTools) {
                McpClient mcpClient = mcpClientMap.get(agentMcpTool.getPid());
                LinkedHashMap<String, Object> map = null;
                Map<String, Object> metadata = null;
                try {
                    if (agentMcpTool.getMcpToolParameters() != null) {
                        map = objectMapper.readValue(agentMcpTool.getMcpToolParameters(), new TypeReference<>() {
                        });
                    }
                    if (agentMcpTool.getMcpToolMetadata() != null) {
                        metadata = objectMapper.readValue(agentMcpTool.getMcpToolMetadata(), new TypeReference<>() {
                        });
                    }
                } catch (Exception e) {
                    log.error(e.getMessage(), e);
                }
                if (map != null) {
                    JsonObjectSchema jsonObjectSchema = (JsonObjectSchema) JsonSchemaElementJsonUtils.fromMap(map);
                    McpToolExecutor mcpToolExecutor = new McpToolExecutor(mcpClient, agentMcpTool.getMcpToolName());
                    ToolSpecification toolSpecification = ToolSpecification.builder()
                            .parameters(jsonObjectSchema)
                            .name(agentMcpTool.getMcpToolName())
                            .description(agentMcpTool.getMcpToolDescription())
                            .metadata(metadata)
                            .build();
                    toolsProvider.put(toolSpecification, mcpToolExecutor);
                }
            }
        }
        // 所有工具最终统一包一层：在工具执行线程恢复登录用户的安全上下文，并在执行前再做一次权限校验。
        if (loginUser != null) {
            Map<ToolSpecification, ToolExecutor> wrapped = new LinkedHashMap<>();
            for (Map.Entry<ToolSpecification, ToolExecutor> entry : toolsProvider.entrySet()) {
                String permission = toolPermissions.get(entry.getKey().name());
                wrapped.put(entry.getKey(),
                        new SecurityContextToolExecutor(entry.getValue(), loginUser, permission));
            }
            toolsProvider = wrapped;
        }
        return new ToolProviderResult(toolsProvider);
    }

    private boolean hasPermission(String permission) {
        if (loginUser == null || loginUser.getPermissions() == null) {
            return false;
        }
        return loginUser.getPermissions().contains(Constants.ALL_PERMISSION)
                || loginUser.getPermissions().contains(permission);
    }

    private String currentUsername() {
        return loginUser == null ? "anonymous" : loginUser.getUsername();
    }

    public AIAgent getAiAgent() {
        return aiAgent;
    }

    public boolean isEnableFlowTool() {
        return enableFlowTool;
    }
}
