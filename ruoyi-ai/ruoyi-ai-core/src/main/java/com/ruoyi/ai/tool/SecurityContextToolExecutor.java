package com.ruoyi.ai.tool;

import java.util.Collections;
import java.util.Set;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.utils.StringUtils;

import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.invocation.InvocationContext;
import dev.langchain4j.service.tool.ToolExecutor;
import dev.langchain4j.service.tool.ToolExecutionResult;

/**
 * 在工具执行线程中恢复当前登录用户的安全上下文，并在执行前校验工具权限。
 *
 * <p>LangChain4j 的工具回调可能运行在模型/Reactor 的异步线程中，默认拿不到请求线程里的
 * SecurityContext。构造 JToolProvider 时已经捕获了当前登录用户，这里在每次工具调用时把它
 * 临时放入 SecurityContextHolder，工具方法里调用 SecurityUtils、@DataScope 相关逻辑才能
 * 拿到真实的登录身份和权限。</p>
 */
public class SecurityContextToolExecutor implements ToolExecutor
{
    private final ToolExecutor delegate;
    private final LoginUser loginUser;
    private final String permission;

    public SecurityContextToolExecutor(ToolExecutor delegate, LoginUser loginUser, String permission)
    {
        this.delegate = delegate;
        this.loginUser = loginUser;
        this.permission = permission;
    }

    @Override
    public String execute(ToolExecutionRequest request, Object memoryId)
    {
        if (StringUtils.isNotEmpty(permission) && !hasPermission())
        {
            String account = loginUser == null ? "未登录" : loginUser.getUsername();
            return "权限不足：当前登录账号（" + account + "）没有执行该操作的权限（" + permission + "）。";
        }
        SecurityContext previous = SecurityContextHolder.getContext();
        try
        {
            if (loginUser != null)
            {
                SecurityContext context = SecurityContextHolder.createEmptyContext();
                Authentication authentication = new UsernamePasswordAuthenticationToken(
                        loginUser, null, Collections.emptyList());
                context.setAuthentication(authentication);
                SecurityContextHolder.setContext(context);
            }
            return delegate.execute(request, memoryId);
        }
        finally
        {
            SecurityContextHolder.setContext(previous);
        }
    }

    @Override
    public ToolExecutionResult executeWithContext(ToolExecutionRequest request, InvocationContext context)
    {
        if (StringUtils.isNotEmpty(permission) && !hasPermission())
        {
            String account = loginUser == null ? "未登录" : loginUser.getUsername();
            String denied = "权限不足：当前登录账号（" + account + "）没有执行该操作的权限（" + permission + "）。";
            return ToolExecutionResult.builder().resultText(denied).build();
        }
        SecurityContext previous = SecurityContextHolder.getContext();
        try
        {
            if (loginUser != null)
            {
                SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
                Authentication authentication = new UsernamePasswordAuthenticationToken(
                        loginUser, null, Collections.emptyList());
                securityContext.setAuthentication(authentication);
                SecurityContextHolder.setContext(securityContext);
            }
            return delegate.executeWithContext(request, context);
        }
        finally
        {
            SecurityContextHolder.setContext(previous);
        }
    }

    private boolean hasPermission()
    {
        if (loginUser == null || loginUser.getPermissions() == null)
        {
            return false;
        }
        Set<String> permissions = loginUser.getPermissions();
        return permissions.contains(Constants.ALL_PERMISSION) || permissions.contains(permission);
    }
}
