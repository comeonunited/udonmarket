package com.udonmarket.backend.user.service;

import com.udonmarket.backend.common.exception.CustomException;
import com.udonmarket.backend.common.exception.ErrorCode;
import com.udonmarket.backend.config.jwt.JwtTokenProvider;
import com.udonmarket.backend.user.dto.request.LoginRequest;
import com.udonmarket.backend.user.dto.response.LoginResponse;
import com.udonmarket.backend.user.dto.response.TokenResponse;
import com.udonmarket.backend.user.entity.User;
import com.udonmarket.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    // Refresh Token 저장소 (실제 환경에서는 Redis 사용 권장)
    private final Map<String, String> refreshTokenStore = new ConcurrentHashMap<>();

    @Override
    @Transactional
    public LoginResponse login(LoginRequest request) {
        log.info("로그인 시도: {}", request.getEmail());

        // 1. 사용자 조회
        User user = userRepository.findByUserName(request.getEmail())
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        // 2. 비밀번호 확인
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new CustomException(ErrorCode.INVALID_PASSWORD);
        }

        // 3. 권한 설정 (user_type에 따라 다르게 설정 가능)
        String role = "ROLE_USER";
        if (user.getUserType().getType().equals("SELLER")) {
            role = "ROLE_SELLER";
        }

        // 4. JWT 토큰 생성
        String accessToken = jwtTokenProvider.createAccessToken(
                user.getUserName(),
                Collections.singletonList(role)
        );

        String refreshToken = null;
        if (request.isKeepLogin()) {
            refreshToken = jwtTokenProvider.createRefreshToken(user.getUserName());
            // Refresh Token 저장 (실제로는 Redis에 저장)
            refreshTokenStore.put(user.getUserName(), refreshToken);
        }

        log.info("로그인 성공: userId={}, email={}", user.getId(), user.getUserName());

        return LoginResponse.builder()
                .userId(user.getId())
                .email(user.getUserName())
                .name(user.getName())
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtTokenProvider.getAccessTokenValidity())
                .build();
    }

    @Override
    @Transactional
    public TokenResponse refreshToken(String refreshToken) {
        log.info("토큰 갱신 시도");

        // 1. Refresh Token 유효성 검증
        if (!jwtTokenProvider.validateToken(refreshToken)) {
            throw new CustomException(ErrorCode.INVALID_REFRESH_TOKEN);
        }

        // 2. Refresh Token에서 이메일 추출
        String email = jwtTokenProvider.getEmailFromToken(refreshToken);

        // 3. 저장된 Refresh Token과 비교
        String storedRefreshToken = refreshTokenStore.get(email);
        if (storedRefreshToken == null || !storedRefreshToken.equals(refreshToken)) {
            throw new CustomException(ErrorCode.INVALID_REFRESH_TOKEN);
        }

        // 4. 사용자 조회
        User user = userRepository.findByUserName(email)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        // 5. 새로운 Access Token 생성
        String role = user.getUserType().getType().equals("SELLER") ? "ROLE_SELLER" : "ROLE_USER";
        String newAccessToken = jwtTokenProvider.createAccessToken(
                user.getUserName(),
                Collections.singletonList(role)
        );

        log.info("토큰 갱신 완료: email={}", email);

        return TokenResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtTokenProvider.getAccessTokenValidity())
                .build();
    }

    @Override
    @Transactional
    public void logout(String accessToken) {
        // Access Token에서 이메일 추출
        String email = jwtTokenProvider.getEmailFromToken(accessToken);

        // Refresh Token 삭제
        refreshTokenStore.remove(email);

        log.info("로그아웃 완료: email={}", email);
    }
}