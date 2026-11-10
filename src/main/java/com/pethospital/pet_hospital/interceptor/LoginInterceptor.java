package com.pethospital.pet_hospital.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pethospital.pet_hospital.common.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 登录 + 角色权限拦截器
 * 规则：
 * 1. 没登录（Session 里没有 userId）→ API 返回 401 JSON，页面重定向到 /login
 * 2. 已登录但角色不符 → 重定向到自己角色的首页
 */
@Component
public class LoginInterceptor implements HandlerInterceptor {

    // 角色访问规则：{路径前缀, 需要的角色}，按前缀匹配，从上到下第一个命中的生效
    private static final String[][] ROLE_RULES = {
            {"/api/admin", "ADMIN"},
            {"/api/doctor", "DOCTOR"},
            {"/api/appointment/all", "ADMIN"},      // 管理员预约管理接口
            {"/api/appointment/doctor", "DOCTOR"},  // 医生端预约列表接口
            {"/admin", "ADMIN"},
            {"/doctor", "DOCTOR"},
            {"/owner", "OWNER"},
    };

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        Long userId = (Long) request.getSession().getAttribute("userId");
        String role = (String) request.getSession().getAttribute("role");
        String uri = request.getRequestURI();

        // 1. 未登录
        if (userId == null) {
            if (uri.startsWith("/api/")) {
                // 接口请求：返回 401 JSON，符合规范 code=401 未登录
                Result<Object> result = new Result<>();
                result.setCode(401);
                result.setMsg("请先登录");
                response.setStatus(401);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write(new ObjectMapper().writeValueAsString(result));
            } else {
                // 页面请求：重定向到登录页
                response.sendRedirect("/login");
            }
            return false;
        }

        // 2. 已登录，检查角色是否符合该路径的要求
        for (String[] rule : ROLE_RULES) {
            if (uri.startsWith(rule[0])) {
                if (!rule[1].equals(role)) {
                    response.sendRedirect(getHomeByRole(role));
                    return false;
                }
                break;
            }
        }

        return true;
    }

    // 根据角色返回对应首页，用于无权限时跳转
    private String getHomeByRole(String role) {
        if ("ADMIN".equals(role)) return "/admin/home";
        if ("DOCTOR".equals(role)) return "/doctor/home";
        return "/owner/home";
    }
}
