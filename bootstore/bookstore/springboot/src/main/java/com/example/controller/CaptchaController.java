package com.example.controller;

import com.example.common.Result;
import com.example.service.CaptchaService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;

@RestController
public class CaptchaController {
    @Resource
    private CaptchaService captchaService;

    @GetMapping("/captcha")
    public Result create(@RequestParam String purpose,
                         @RequestParam(required = false) String previousId,
                         HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store, max-age=0");
        return Result.success(captchaService.create(purpose, previousId));
    }
}
