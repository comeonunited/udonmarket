package com.udonmarket.backend.user.service;

import com.udonmarket.backend.config.jwt.JwtUtil;
import com.udonmarket.backend.user.dto.response.EmailCheckResponse;
import com.udonmarket.backend.user.dto.request.SignupRequest;
import com.udonmarket.backend.user.dto.response.SignupResponse;
import com.udonmarket.backend.user.dto.request.LoginRequest;
import com.udonmarket.backend.user.dto.response.LoginResponse;
import com.udonmarket.backend.user.entity.User;
import com.udonmarket.backend.user.entity.UserType;
import com.udonmarket.backend.user.repository.UserRepository;
import com.udonmarket.backend.user.repository.UserTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserTypeRepository userTypeRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    /** 이메일(아이디) 중복 확인 */
    public EmailCheckResponse checkEmailDuplicate(String email) {
        boolean exists = userRepository.existsByUserName(email);
        return exists
                ? new EmailCheckResponse(false, "이미 사용 중인 이메일입니다.")
                : new EmailCheckResponse(true,  "사용 가능한 이메일입니다.");
    }

    /** 회원가입 */
    @Transactional
    public SignupResponse signup(SignupRequest dto) {

        // 비밀번호 일치 검증
        if (!dto.getPassword().equals(dto.getPassword2())) {
            throw new IllegalArgumentException("비밀번호가 일치하지 않습니다.");
        }

        // 이메일 중복 검증
        if (userRepository.existsByUserName(dto.getEmail())) {
            throw new IllegalArgumentException("이미 사용 중인 이메일입니다.");
        }

        // userType 조회 — user_type 테이블이 이미 DB에 존재하는 상태
        String typeValue = "seller".equals(dto.getUserType()) ? "seller" : "user";
        UserType userType = userTypeRepository.findByType(typeValue)
                .orElseThrow(() -> new IllegalStateException(
                        "'" + typeValue + "' 타입이 user_type 테이블에 없습니다. DBeaver에서 데이터를 확인해주세요."));

        // 성별 변환
        User.Gender gender = convertGender(dto.getGenderDigit());

        // 비밀번호 암호화
        String encodedPassword = passwordEncoder.encode(dto.getPassword());

        User user = User.builder()
                .userType(userType)
                .userName(dto.getEmail())
                .password(encodedPassword)
                .name(dto.getName())
                .birth(dto.getBirth())
                .phone(dto.getPhone())
                .gender(gender)
                .build();

        User savedUser = userRepository.save(user);

        // JWT Access Token 발급
        String accessToken = jwtUtil.generateAccessToken(savedUser.getUserName());

        return new SignupResponse(savedUser.getId(), savedUser.getUserName(),
                "회원가입이 완료되었습니다.", accessToken);
    }

    /** 로그인 */
    public LoginResponse login(LoginRequest dto) {

        // 이메일로 유저 조회
        User user = userRepository.findByUserName(dto.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("이메일 또는 비밀번호가 올바르지 않습니다."));

        // 비밀번호 검증 (BCrypt 비교)
        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new IllegalArgumentException("이메일 또는 비밀번호가 올바르지 않습니다.");
        }

        // JWT 발급
        String accessToken  = jwtUtil.generateAccessToken(user.getUserName());
        String refreshToken = jwtUtil.generateRefreshToken(user.getUserName());

        return new LoginResponse(
                user.getId(),
                user.getUserName(),
                accessToken,
                refreshToken,
                "로그인이 완료되었습니다."
        );
    }

    /** 주민번호 성별 자리 → Gender 변환 */
    private User.Gender convertGender(String genderDigit) {
        if (genderDigit == null || genderDigit.isBlank()) return User.Gender.N;
        return switch (genderDigit.trim()) {
            case "1", "3" -> User.Gender.M;
            case "2", "4" -> User.Gender.W;
            default        -> User.Gender.N;
        };
    }
}