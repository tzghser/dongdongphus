package com.example.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 前端使用 history 路由，刷新页面时把页面地址转发回 index.html
 */
@Controller
public class SpaController {

    @GetMapping({
            "/login",
            "/register",
            "/forgot-password",
            "/404",
            "/manager",
            "/manager/**",
            "/front",
            "/front/**"
    })
    public String forwardToIndex() {
        return "forward:/index.html";
    }
}
