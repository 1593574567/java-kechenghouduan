package com.ruoyi.ai.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;

import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.utils.SecurityUtils;

import dev.langchain4j.service.tool.ToolExecutor;

class SecurityContextToolExecutorTest
{
    @AfterEach
    void clearContext()
    {
        SecurityContextHolder.clearContext();
    }

    @Test
    void deniesToolWithoutRequiredPermission()
    {
        LoginUser user = loginUser("lab_stu", 100L, "lab:device:query");
        AtomicBoolean called = new AtomicBoolean(false);
        ToolExecutor delegate = (request, memoryId) -> {
            called.set(true);
            return "we should not be called";
        };
        SecurityContextToolExecutor executor = new SecurityContextToolExecutor(delegate, user, "lab:repair:assign");

        String result = executor.execute(null, null);

        assertTrue(result.contains("权限不足"));
        assertFalse(called.get());
    }

    @Test
    void restoresLoginUserForToolExecution()
    {
        LoginUser user = loginUser("lab_stu", 100L, "lab:device:query");
        ToolExecutor delegate = (request, memoryId) -> SecurityUtils.getUsername();
        SecurityContextToolExecutor executor = new SecurityContextToolExecutor(delegate, user, "lab:device:query");

        String result = executor.execute(null, null);

        assertEquals("lab_stu", result);
    }

    @Test
    void wildcardPermissionAllowsAdminTool()
    {
        LoginUser admin = loginUser("admin", 1L, "*:*:*");
        ToolExecutor delegate = (request, memoryId) -> "ok";
        SecurityContextToolExecutor executor = new SecurityContextToolExecutor(delegate, admin, "lab:device:remove");

        String result = executor.execute(null, null);

        assertEquals("ok", result);
    }

    private LoginUser loginUser(String username, Long userId, String... permissions)
    {
        SysUser user = new SysUser();
        user.setUserId(userId);
        user.setUserName(username);
        user.setNickName("测试用户");
        return new LoginUser(userId, 103L, user, new HashSet<>(Arrays.asList(permissions)));
    }
}
