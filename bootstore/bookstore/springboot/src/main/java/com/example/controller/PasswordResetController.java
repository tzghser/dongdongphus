package com.example.controller;
import com.example.common.Result;
import com.example.service.PasswordResetService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/password-reset")
public class PasswordResetController {
 @Resource private PasswordResetService service;
 public record Form(String username,String email,String code,String newPassword){}
 @PostMapping("/send") public Result send(@RequestBody Form f){return Result.success(service.send(f.username(),f.email()));}
 @PostMapping("/confirm") public Result reset(@RequestBody Form f){service.reset(f.username(),f.email(),f.code(),f.newPassword());return Result.success();}
}
