package com.ruoyi.ai.tool;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记某个 AI 工具方法所需的菜单权限。
 *
 * <p>JToolProvider 会按当前登录账号的权限过滤工具，并在真正执行工具前再次校验，
 * 确保智能体只能调用登录账号本来就能在后台完成的操作。</p>
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ToolPermission
{
    /** 与后台 @PreAuthorize 中一致的权限标识，例如 lab:repair:assign */
    String value();
}
