package com.daengdong.daengdong.service;

import com.daengdong.daengdong.dto.request.*;
import com.daengdong.daengdong.dto.response.*;
import com.daengdong.daengdong.entity.*;
import com.daengdong.daengdong.repository.*;
import com.daengdong.daengdong.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final EmailService emailService;

    public AuthResponse signup(SignupRequest request) {
        if (userRepository.existsByUsername(request.getUsername()))
            throw new IllegalArgumentException("이미 사용 중인 아이디입니다.");
        if (request.getEmail() != null && userRepository.existsByEmail(request.getEmail()))
            throw new IllegalArgumentException("이미 사용 중인 이메일입니다.");
        if (userRepository.existsByNickname(request.getNickname()))
            throw new IllegalArgumentException("이미 사용 중인 닉네임입니다.");

        User user = User.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .nickname(request.getNickname())
                .email(request.getEmail())
                .profileImageUrl(request.getProfileImageUrl())
                .build();

        User saved = userRepository.save(user);
        return buildAuthResponse(saved, List.of());
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("아이디 또는 비밀번호가 올바르지 않습니다."));
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword()))
            throw new IllegalArgumentException("아이디 또는 비밀번호가 올바르지 않습니다.");

        String token = jwtUtil.generateToken(user.getUsername(), user.getId());
        List<DogResponse> dogs = user.getDogs() == null ? List.of() :
                user.getDogs().stream().map(this::toDogResponse).collect(Collectors.toList());

        return buildAuthResponse(user, dogs);
    }

    public AuthResponse refresh(RefreshTokenRequest request) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(request.getRefreshToken())
                .orElseThrow(() -> new IllegalArgumentException("리프레시 토큰을 찾을 수 없습니다."));
        if (refreshToken.isRevoked() || refreshToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("만료되었거나 폐기된 리프레시 토큰입니다.");
        }
        if (!jwtUtil.validateToken(refreshToken.getToken())) {
            throw new IllegalArgumentException("유효하지 않은 리프레시 토큰입니다.");
        }

        refreshToken.setRevoked(true);
        User user = refreshToken.getUser();
        List<DogResponse> dogs = user.getDogs() == null ? List.of() :
                user.getDogs().stream().map(this::toDogResponse).collect(Collectors.toList());
        return buildAuthResponse(user, dogs);
    }

    public void logout(RefreshTokenRequest request) {
        refreshTokenRepository.findByToken(request.getRefreshToken())
                .ifPresent(token -> token.setRevoked(true));
    }

    @Transactional(readOnly = true)
    public FindUsernameResponse findUsername(FindUsernameRequest request) {
        User user = (request.getNickname() == null || request.getNickname().isBlank())
                ? userRepository.findByEmail(request.getEmail())
                        .orElseThrow(() -> new IllegalArgumentException("일치하는 계정을 찾을 수 없습니다."))
                : userRepository.findByEmailAndNickname(request.getEmail(), request.getNickname())
                        .orElseThrow(() -> new IllegalArgumentException("일치하는 계정을 찾을 수 없습니다."));
        return FindUsernameResponse.builder().username(user.getUsername()).build();
    }

    public PasswordResetResponse requestPasswordReset(PasswordResetRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .filter(found -> request.getEmail().equals(found.getEmail()))
                .orElseThrow(() -> new IllegalArgumentException("일치하는 계정을 찾을 수 없습니다."));

        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(30);
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .user(user)
                .token(UUID.randomUUID().toString())
                .expiresAt(expiresAt)
                .build();
        passwordResetTokenRepository.save(resetToken);
        emailService.sendPasswordReset(user.getEmail(), resetToken.getToken());

        return PasswordResetResponse.builder()
                .resetToken(resetToken.getToken())
                .expiresAt(expiresAt)
                .build();
    }

    public void resetPassword(PasswordResetConfirmRequest request) {
        PasswordResetToken resetToken = passwordResetTokenRepository.findByToken(request.getResetToken())
                .orElseThrow(() -> new IllegalArgumentException("비밀번호 재설정 토큰을 찾을 수 없습니다."));
        if (resetToken.isUsed() || resetToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("만료되었거나 사용된 비밀번호 재설정 토큰입니다.");
        }
        User user = resetToken.getUser();
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        resetToken.setUsed(true);
    }

    public EmailTokenResponse requestEmailVerification(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("유저를 찾을 수 없습니다."));
        if (user.getEmail() == null || user.getEmail().isBlank()) {
            throw new IllegalArgumentException("이메일을 먼저 등록해야 합니다.");
        }
        LocalDateTime expiresAt = LocalDateTime.now().plusHours(24);
        EmailVerificationToken token = emailVerificationTokenRepository.save(EmailVerificationToken.builder()
                .user(user)
                .token(UUID.randomUUID().toString())
                .expiresAt(expiresAt)
                .build());
        emailService.sendEmailVerification(user.getEmail(), token.getToken());
        return EmailTokenResponse.builder()
                .token(token.getToken())
                .expiresAt(expiresAt)
                .devMode(emailService.isDevMode())
                .build();
    }

    public void verifyEmail(EmailVerificationRequest request) {
        EmailVerificationToken token = emailVerificationTokenRepository.findByToken(request.getToken())
                .orElseThrow(() -> new IllegalArgumentException("이메일 인증 토큰을 찾을 수 없습니다."));
        if (token.isUsed() || token.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("만료되었거나 사용된 이메일 인증 토큰입니다.");
        }
        token.getUser().setEmailVerified(true);
        token.setUsed(true);
    }

    private AuthResponse buildAuthResponse(User user, List<DogResponse> dogs) {
        String accessToken = jwtUtil.generateToken(user.getUsername(), user.getId());
        String refreshToken = jwtUtil.generateRefreshToken(user.getUsername(), user.getId());
        refreshTokenRepository.save(RefreshToken.builder()
                .user(user)
                .token(refreshToken)
                .expiresAt(LocalDateTime.now().plusNanos(jwtUtil.getRefreshTokenExpiration() * 1_000_000))
                .build());

        return AuthResponse.builder()
                .accessToken(accessToken).refreshToken(refreshToken).tokenType("Bearer")
                .expiresIn(jwtUtil.getAccessTokenExpiration())
                .userId(user.getId()).username(user.getUsername())
                .nickname(user.getNickname()).email(user.getEmail()).emailVerified(user.getEmailVerified())
                .profileImageUrl(user.getProfileImageUrl())
                .primaryDogId(user.getPrimaryDogId()).dogs(dogs)
                .build();
    }

    @Transactional(readOnly = true)
    public UserResponse getMyInfo(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("유저를 찾을 수 없습니다."));
        List<DogResponse> dogs = user.getDogs() == null ? List.of() :
                user.getDogs().stream().map(this::toDogResponse).collect(Collectors.toList());
        return UserResponse.builder()
                .id(user.getId()).username(user.getUsername())
                .nickname(user.getNickname()).email(user.getEmail())
                .emailVerified(user.getEmailVerified())
                .profileImageUrl(user.getProfileImageUrl())
                .primaryDogId(user.getPrimaryDogId())
                .createdAt(user.getCreatedAt()).dogs(dogs).build();
    }

    public boolean isUsernameTaken(String username) {
        return userRepository.existsByUsername(username);
    }

    public boolean isEmailTaken(String email) {
        return userRepository.existsByEmail(email);
    }

    public boolean isNicknameTaken(String nickname) {
        return userRepository.existsByNickname(nickname);
    }

    public DogResponse toDogResponse(Dog dog) {
        return DogResponse.builder()
                .id(dog.getId()).name(dog.getName()).breed(dog.getBreed())
                .weight(dog.getWeight()).birthDate(dog.getBirthDate())
                .gender(dog.getGender() != null ? dog.getGender().name() : null)
                .isNeutered(dog.getIsNeutered()).profileImageUrl(dog.getProfileImageUrl())
                .memo(dog.getMemo())
                .hasMedicalCondition(dog.getHasMedicalCondition())
                .medicalNotes(dog.getMedicalNotes())
                .heatSensitive(dog.getHeatSensitive())
                .respiratorySensitive(dog.getRespiratorySensitive())
                .pawSensitivity(dog.getPawSensitivity() != null ? dog.getPawSensitivity().name() : null)
                .warningTemperature(dog.getWarningTemperature())
                .warningHumidity(dog.getWarningHumidity())
                .warningFineDust(dog.getWarningFineDust())
                .createdAt(dog.getCreatedAt()).build();
    }
}
