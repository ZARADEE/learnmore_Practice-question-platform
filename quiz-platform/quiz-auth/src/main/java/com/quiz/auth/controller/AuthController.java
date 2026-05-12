package com.quiz.auth.controller;

import com.quiz.auth.dto.LoginRequest;
import com.quiz.auth.dto.RegisterRequest;
import com.quiz.auth.dto.TokenResponse;
import com.quiz.auth.service.AuthService;
import com.quiz.common.response.R;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public R<TokenResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        return R.ok(authService.login(request, resolveClientFingerprint(httpRequest)));
    }

    @PostMapping("/register")
    public R<TokenResponse> register(@Valid @RequestBody RegisterRequest request) {
        return R.ok("注册成功", authService.register(request));
    }

    @PostMapping("/refresh")
    public R<TokenResponse> refresh(@RequestBody Map<String, String> body) {
        String refreshToken = body.get("refreshToken");
        return R.ok(authService.refreshToken(refreshToken));
    }

    private String resolveClientFingerprint(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwardedFor)) {
            return forwardedFor.split(",")[0].trim();
        }

        String realIp = request.getHeader("X-Real-IP");
        if (StringUtils.hasText(realIp)) {
            return realIp.trim();
        }

        return request.getRemoteAddr();
    }
}
