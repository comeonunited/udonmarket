package com.udonmarket.backend.user.controller;

import com.udonmarket.backend.common.response.ApiResponse;
import com.udonmarket.backend.user.dto.request.LoginRequest;
import com.udonmarket.backend.user.dto.response.LoginResponse;
import com.udonmarket.backend.user.dto.response.TokenResponse;
import com.udonmarket.backend.user.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * 로그인
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest request) {
        log.info("POST /users/login - email: {}", request.getEmail());
        LoginResponse response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success(response, "로그인에 성공했습니다"));
    }

    /**
     * 토큰 갱신
     */
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<TokenResponse>> refreshToken(
            @RequestHeader("Authorization") String authorization) {
        log.info("POST /users/refresh");
        String refreshToken = authorization.substring(7); // "Bearer " 제거
        TokenResponse response = authService.refreshToken(refreshToken);
        return ResponseEntity.ok(ApiResponse.success(response, "토큰이 갱신되었습니다"));
    }

    /**
     * 로그아웃
     */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @RequestHeader("Authorization") String authorization) {
        log.info("POST /users/logout");
        String accessToken = authorization.substring(7); // "Bearer " 제거
        authService.logout(accessToken);
        return ResponseEntity.ok(ApiResponse.success(null, "로그아웃되었습니다"));
    }
}