package com.quiz.auth.service;

import com.quiz.auth.dto.LoginRequest;
import com.quiz.auth.dto.RegisterRequest;
import com.quiz.auth.dto.TokenResponse;
import com.quiz.auth.security.JwtTokenProvider;
import com.quiz.common.cache.RateLimiter;
import com.quiz.common.enums.Role;
import com.quiz.common.enums.UserStatus;
import com.quiz.common.exception.BusinessException;
import com.quiz.user.entity.User;
import com.quiz.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserService userService;
    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordEncoder passwordEncoder;
    private final RateLimiter rateLimiter;

    public TokenResponse login(LoginRequest request, String clientFingerprint) {
        String rateLimitKey = buildLoginRateLimitKey(request.getUsername(), clientFingerprint);
        if (!rateLimiter.tryAcquire(rateLimitKey, 8, 300)) {
            throw new BusinessException("登录尝试过于频繁，请 5 分钟后再试");
        }

        User user = userService.findByUsername(request.getUsername())
                .orElseThrow(() -> new BusinessException("Invalid username or password"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException("Invalid username or password");
        }
        if (user.getStatus() == UserStatus.DISABLED) {
            throw new BusinessException("Account is disabled");
        }

        return generateTokenResponse(user);
    }

    private String buildLoginRateLimitKey(String username, String clientFingerprint) {
        String normalizedUsername = StringUtils.hasText(username)
                ? username.trim().toLowerCase(Locale.ROOT)
                : "anonymous";
        String normalizedFingerprint = StringUtils.hasText(clientFingerprint)
                ? clientFingerprint.trim().toLowerCase(Locale.ROOT)
                : "unknown-client";
        return "auth:login:" + normalizedUsername + ":" + normalizedFingerprint;
    }

    public TokenResponse register(RegisterRequest request) {
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName());
        user.setEmail(request.getEmail());
        user.setRole(Role.STUDENT);

        User saved = userService.createUser(user);
        return generateTokenResponse(saved);
    }

    public TokenResponse refreshToken(String refreshToken) {
        if (!jwtTokenProvider.validateToken(refreshToken)) {
            throw new BusinessException(401, "Refresh token expired, please log in again");
        }

        String userId = jwtTokenProvider.getUserIdFromToken(refreshToken);
        User user = userService.getById(userId);
        if (user.getStatus() == UserStatus.DISABLED) {
            throw new BusinessException("Account is disabled");
        }
        return generateTokenResponse(user);
    }

    private TokenResponse generateTokenResponse(User user) {
        String accessToken = jwtTokenProvider.generateAccessToken(
                user.getId(), user.getUsername(), user.getRole().name());
        String refreshToken = jwtTokenProvider.generateRefreshToken(
                user.getId(), user.getUsername(), user.getRole().name());

        return new TokenResponse(
                accessToken,
                refreshToken,
                jwtTokenProvider.getAccessTokenExpiration() / 1000,
                user.getRole().name(),
                user.getUsername(),
                user.getRealName()
        );
    }
}
