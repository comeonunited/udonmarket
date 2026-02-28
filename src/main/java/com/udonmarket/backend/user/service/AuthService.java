package com.udonmarket.backend.user.service;

import com.udonmarket.backend.user.dto.request.LoginRequest;
import com.udonmarket.backend.user.dto.response.LoginResponse;
import com.udonmarket.backend.user.dto.response.TokenResponse;

public interface AuthService {
    LoginResponse login(LoginRequest request);
    TokenResponse refreshToken(String refreshToken);
    void logout(String accessToken);
}