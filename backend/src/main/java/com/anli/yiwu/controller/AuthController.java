package com.anli.yiwu.controller;

import com.anli.yiwu.common.Result;
import com.anli.yiwu.dto.AuthDtos;
import com.anli.yiwu.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "认证")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "注册（手机号 + 密码，可选填学号/学院/姓名完成学号认证）")
    @PostMapping("/register")
    public Result<AuthDtos.LoginResp> register(@Valid @RequestBody AuthDtos.RegisterReq req) {
        return Result.ok(authService.register(req));
    }

    @Operation(summary = "登录（手机号或昵称 + 密码）")
    @PostMapping("/login")
    public Result<AuthDtos.LoginResp> login(@Valid @RequestBody AuthDtos.LoginReq req) {
        return Result.ok(authService.login(req));
    }

    @Operation(summary = "退出登录（token 写入 Redis 黑名单立即失效）")
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            authService.logout(header.substring(7));
        }
        return Result.ok();
    }
}
