package com.library.controller;

import com.library.common.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

@RestController
public class HealthController {

    @GetMapping("/")
    public Result<Map<String, Object>> index() {
        return Result.success(Map.of(
            "name", "图书管理系统 API",
            "version", "1.0.0",
            "endpoints", Map.of(
                "登录", "POST /api/auth/login",
                "注册", "POST /api/auth/register",
                "图书列表", "GET /api/books/list",
                "分类列表", "GET /api/categories",
                "健康检查", "GET /health"
            )
        ));
    }

    @GetMapping("/health")
    public Result<Map<String, String>> health() {
        return Result.success(Map.of("status", "UP"));
    }
}
