package com.pethospital.pet_hospital.config;

import com.pethospital.pet_hospital.interceptor.LoginInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Autowired
    private LoginInterceptor loginInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginInterceptor)
                .addPathPatterns("/**") // 拦截所有请求，具体放行在下面
                .excludePathPatterns(
                        "/login",        // 登录页
                        "/register",     // 注册页
                        "/forgot-password",       // 找回密码页
                        "/api/login",    // 登录接口
                        "/api/register", // 注册接口
                        "/api/forgot-password",   // 找回密码接口
                        "/error",        // Spring 默认错误页
                        "/favicon.ico"
                );
    }
}
