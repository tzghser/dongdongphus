package com.example.common.config;

import jakarta.annotation.Resource;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Resource
    private JWTInterceptor jwtInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/",                 // 首页
                        "/index.html",       // 前端入口
                        "/favicon.ico",      // 网页图标
                        "/book.ico",         // 项目图标
                        "/assets/**",        // 前端所有的 js/css/图片资源
                        "/error",            // SpringBoot 默认错误页
                        "/login",            // 登录接口及登录页
                        "/captcha",          // 登录/注册图片验证码
                        "/forgot-password",  // 找回密码页面
                        "/password-reset/**",
                        "/register",         // 注册接口及注册页
                        "/404",              // 前端 404 页
                        "/manager/**",       // 后台页面路由
                        "/front/**",         // 前台页面路由
                        "/files/download/**"          // 本地文件/图片下载
                );
    }
}
