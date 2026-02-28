package com.udonmarket.backend.user.controller;

import com.udonmarket.backend.user.dto.response.EmailCheckResponse;
import com.udonmarket.backend.user.dto.request.SignupRequest;
import com.udonmarket.backend.user.dto.response.SignupResponse;
import com.udonmarket.backend.user.dto.request.LoginRequest;
import com.udonmarket.backend.user.dto.response.LoginResponse;
import com.udonmarket.backend.user.service.SmsVerificationService;
import com.udonmarket.backend.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final SmsVerificationService smsVerificationService;

    /**
     * 이메일 중복 확인
     * GET /api/users/check-email?email=example@udong.com
     */
    @GetMapping("/check-email")
    public ResponseEntity<EmailCheckResponse> checkEmail(@RequestParam String email) {
        return ResponseEntity.ok(userService.checkEmailDuplicate(email));
    }

    /**
     * SMS 인증번호 발송
     * POST /api/users/sms/send
     * body: { "phone": "01012345678" }
     */
    @PostMapping("/sms/send")
    public ResponseEntity<Map<String, String>> sendSms(@RequestBody Map<String, String> body) {
        String phone = body.get("phone");
        if (phone == null || phone.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "휴대폰 번호를 입력해주세요."));
        }
        smsVerificationService.sendCode(phone);
        return ResponseEntity.ok(Map.of("message", "인증번호가 발송되었습니다."));
    }

    /**
     * SMS 인증번호 검증
     * POST /api/users/sms/verify
     * body: { "phone": "01012345678", "code": "123456" }
     */
    @PostMapping("/sms/verify")
    public ResponseEntity<Map<String, Object>> verifySms(@RequestBody Map<String, String> body) {
        String phone = body.get("phone");
        String code  = body.get("code");
        boolean valid = smsVerificationService.verifyCode(phone, code);
        if (!valid) {
            return ResponseEntity.badRequest().body(Map.of("verified", false, "message", "인증번호가 올바르지 않거나 만료되었습니다."));
        }
        return ResponseEntity.ok(Map.of("verified", true, "message", "인증이 완료되었습니다."));
    }

    /**
     * 회원가입
     * POST /api/users/signup
     */
    @PostMapping("/signup")
    public ResponseEntity<SignupResponse> signup(@RequestBody SignupRequest dto) {
        return ResponseEntity.ok(userService.signup(dto));
    }

    /**
     * 로그인
     * POST /api/users/login
     */
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest dto) {
        return ResponseEntity.ok(userService.login(dto));
    }
}