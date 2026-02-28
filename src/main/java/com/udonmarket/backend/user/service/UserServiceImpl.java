package com.udonmarket.backend.user.service;

import com.udonmarket.backend.common.exception.CustomException;
import com.udonmarket.backend.common.exception.ErrorCode;
import com.udonmarket.backend.user.dto.request.SignupRequest;
import com.udonmarket.backend.user.dto.response.SignupResponse;
import com.udonmarket.backend.user.entity.User;
import com.udonmarket.backend.user.entity.UserType;
import com.udonmarket.backend.user.repository.UserRepository;
import com.udonmarket.backend.user.repository.UserTypeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserTypeRepository userTypeRepository;
    private final PasswordEncoder passwordEncoder;

    // 인증번호 임시 저장소 (실제 환경에서는 Redis 사용 권장)
    private final Map<String, String> verificationCodes = new ConcurrentHashMap<>();

    @Override
    @Transactional
    public SignupResponse signup(SignupRequest request) {
        log.info("회원가입 시도: {}", request.getEmail());

        // 1. 비밀번호 일치 확인
        if (!request.getPassword().equals(request.getPassword2())) {
            throw new CustomException(ErrorCode.PASSWORD_MISMATCH);
        }

        // 2. 이메일 중복 확인
        if (userRepository.existsByUserName(request.getEmail())) {
            throw new CustomException(ErrorCode.EMAIL_DUPLICATE);
        }

        // 3. 휴대폰 중복 확인
        if (userRepository.existsByPhone(request.getPhone())) {
            throw new CustomException(ErrorCode.PHONE_DUPLICATE);
        }

        // 4. UserType 조회
        UserType userType = userTypeRepository.findById(request.getUserTypeId())
                .orElseThrow(() -> new CustomException(ErrorCode.USER_TYPE_NOT_FOUND));

        // 5. 성별 판단
        User.Gender gender = determineGender(request.getGenderDigit());

        // 6. User 엔티티 생성 및 저장
        User user = User.builder()
                .userType(userType)
                .userName(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .name(request.getName())
                .birth(request.getBirth())
                .phone(request.getPhone())
                .gender(gender)
                .build();

        User savedUser = userRepository.save(user);

        log.info("회원가입 완료: userId={}, email={}", savedUser.getId(), savedUser.getUserName());

        return SignupResponse.builder()
                .id(savedUser.getId())
                .email(savedUser.getUserName())
                .nickname(request.getNickname())
                .message("회원가입이 완료되었습니다")
                .build();
    }

    @Override
    public boolean isEmailDuplicate(String email) {
        return userRepository.existsByUserName(email);
    }

    @Override
    public boolean isNicknameDuplicate(String nickname) {
        // TODO: 닉네임 테이블이 별도로 있다면 해당 repository 사용
        // 현재는 User 테이블에 nickname 컬럼이 없으므로 false 반환
        return false;
    }

    @Override
    public String sendVerificationCode(String phone) {
        // 6자리 인증번호 생성
        String code = String.format("%06d", new Random().nextInt(1000000));

        // 임시 저장 (실제로는 Redis에 TTL 3분 설정)
        verificationCodes.put(phone, code);

        // TODO: SMS 발송 로직 구현
        // smsService.send(phone, "[우동마켓] 인증번호: " + code);

        log.info("인증번호 발송: phone={}, code={}", phone, code);

        return code;
    }

    @Override
    public boolean verifyCode(String phone, String code) {
        String savedCode = verificationCodes.get(phone);
        boolean isValid = savedCode != null && savedCode.equals(code);

        if (isValid) {
            // 인증 성공 시 인증번호 삭제
            verificationCodes.remove(phone);
            log.info("인증번호 확인 성공: phone={}", phone);
        } else {
            log.warn("인증번호 확인 실패: phone={}", phone);
        }

        return isValid;
    }

    /**
     * 주민등록번호 뒷자리 첫 번째 숫자로 성별 판단
     * 1, 3: 남성
     * 2, 4: 여성
     */
    private User.Gender determineGender(String genderDigit) {
        return switch (genderDigit) {
            case "1", "3" -> User.Gender.M;
            case "2", "4" -> User.Gender.W;
            default -> User.Gender.N;
        };
    }
}