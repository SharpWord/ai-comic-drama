package com.demo.comicdrama.security;

import java.lang.annotation.*;

/**
 * 标注在 Controller 方法参数上，自动注入当前登录用户 ID。
 * 替代手动从 HttpServletRequest 解析 token 的重复代码。
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface CurrentUserId {
}
