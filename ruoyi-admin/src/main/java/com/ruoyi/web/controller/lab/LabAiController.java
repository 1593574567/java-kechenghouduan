package com.ruoyi.web.controller.lab;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.ai.domain.AIAgent;
import com.ruoyi.ai.domain.AgentFlow;
import com.ruoyi.ai.service.IAIAgentService;
import com.ruoyi.ai.service.IAgentFlowService;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.service.ISysConfigService;

/**
 * 实验室业务页面内嵌 AI 助手 配置接口
 *
 * 业务页面通过该接口获取“实验室设备助手”智能体的基本信息，
 * 智能体的选择规则：
 * 1. 系统参数 lab.ai.agent.id 指定了智能体ID时优先使用；
 * 2. 否则按系统参数 lab.ai.agent.name（默认“实验室设备助手”）查找已启用的 origin 智能体；
 * 3. 若按名称找不到，但系统中只有一个已启用的 origin 智能体，则使用该智能体；
 * 4. 都没有时返回 null，前端提示管理员先配置智能体。
 *
 * @author ruoyi-langchain4j course design
 */
@RestController
@RequestMapping("/lab/ai")
public class LabAiController extends BaseController
{
    @Autowired
    private IAIAgentService aiAgentService;

    @Autowired
    private ISysConfigService sysConfigService;

    @Autowired
    private IAgentFlowService agentFlowService;

    @GetMapping("/agent")
    public AjaxResult agent()
    {
        AIAgent agent = resolveConfiguredAgent();
        if (agent == null)
        {
            return success((Object) null);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", agent.getId());
        data.put("name", agent.getName());
        data.put("description", agent.getDescription());
        data.put("visitUrl", agent.getVisitUrl());
        data.put("agentType", agent.getAgentType());
        data.put("webSearch", agent.getWebSearch());
        data.put("webSearchCount", agent.getWebSearchCount());
        return success(data);
    }

    private AIAgent resolveConfiguredAgent()
    {
        // 1. 显式配置的智能体ID
        String idConfig = sysConfigService.selectConfigByKey("lab.ai.agent.id");
        if (StringUtils.isNotBlank(idConfig))
        {
            try
            {
                AIAgent agent = aiAgentService.selectAiAgentById(Long.valueOf(idConfig.trim()));
                if (isEnabledOrigin(agent))
                {
                    return agent;
                }
            }
            catch (NumberFormatException ignored)
            {
                // 配置值不是数字时忽略，继续按名称查找
            }
        }

        // 2. 已启用的 origin 智能体列表
        AIAgent query = new AIAgent();
        query.setStatus(1);
        List<AIAgent> all = aiAgentService.selectAiAgentList(query);
        List<AIAgent> candidates = new ArrayList<>();
        if (all != null)
        {
            for (AIAgent item : all)
            {
                if (isEnabledOrigin(item))
                {
                    candidates.add(item);
                }
            }
        }

        // 3. 按名称精确匹配
        String nameConfig = sysConfigService.selectConfigByKey("lab.ai.agent.name");
        String agentName = StringUtils.isBlank(nameConfig) ? "实验室设备助手" : nameConfig.trim();
        for (AIAgent item : candidates)
        {
            if (agentName.equals(item.getName()))
            {
                return item;
            }
        }

        // 4. 只有一个可用智能体时作为默认值
        if (candidates.size() == 1)
        {
            return candidates.get(0);
        }
        return null;
    }

    private boolean isEnabledOrigin(AIAgent agent)
    {
        if (agent == null || !Integer.valueOf(1).equals(agent.getStatus()))
        {
            return false;
        }
        return StringUtils.isBlank(agent.getAgentType()) || "origin".equals(agent.getAgentType());
    }

    /**
     * 浮动智能助手抽屉中的“多智能体”快捷入口使用。
     * 默认取系统参数 lab.ai.flow.name（默认“实验室业务多智能体流程”）对应的已启用流程。
     */
    @GetMapping("/flow")
    public AjaxResult flow()
    {
        AgentFlow flow = resolveConfiguredFlow();
        if (flow == null)
        {
            return success((Object) null);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", flow.getId());
        data.put("name", flow.getAgentFlowName());
        data.put("visitUrl", flow.getVisitUrl());
        data.put("implType", flow.getImplType());
        data.put("status", flow.getStatus());
        return success(data);
    }

    private AgentFlow resolveConfiguredFlow()
    {
        String nameConfig = sysConfigService.selectConfigByKey("lab.ai.flow.name");
        String flowName = StringUtils.isBlank(nameConfig) ? "实验室业务多智能体流程" : nameConfig.trim();
        AgentFlow query = new AgentFlow();
        query.setStatus(1);
        query.setAgentFlowName(flowName);
        List<AgentFlow> list = agentFlowService.selectAgentFlowList(query);
        if (list != null)
        {
            for (AgentFlow item : list)
            {
                if (flowName.equals(item.getAgentFlowName())
                        && Integer.valueOf(1).equals(item.getStatus())
                        && StringUtils.isNotBlank(item.getVisitUrl()))
                {
                    return item;
                }
            }
        }
        return null;
    }
}
