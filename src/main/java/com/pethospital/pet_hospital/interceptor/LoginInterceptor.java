package com.pethospital.pet_hospital.interceptor;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Component
public class LoginInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 放行登录和注册接口
        String uri = request.getRequestURI();
        if (uri.contains("/api/login") || uri.contains("/api/register")) {
            return true;
        }

        // 检查 Session 里有没有 userId
        HttpSession session = request.getSession();
        if (session.getAttribute("userId") == null) {
            // 未登录，返回 401
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"msg\":\"未登录，请先登录\",\"data\":null}");
            return false;
        }
        return true;
    }
}