package com.aiagent.controller;

import com.aiagent.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class AuthController {
    
    private final UserService userService;
    
    public AuthController(UserService userService) {
        this.userService = userService;
    }
    
    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }
    
    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }
    
    @PostMapping("/api/login")
    @ResponseBody
    public String login(@RequestParam String username, @RequestParam String password) {
        if (userService.login(username, password)) {
            return "登录成功";
        } else {
            return "用户名或密码错误";
        }
    }
    
    @PostMapping("/api/register")
    @ResponseBody
    public String register(@RequestParam String username, @RequestParam String password, @RequestParam String email) {
        if (userService.register(username, password, email)) {
            return "注册成功";
        } else {
            return "用户名或邮箱已存在";
        }
    }
}
