package com.daengdong.daengdong.service;

import com.daengdong.daengdong.dto.request.*;
import com.daengdong.daengdong.dto.response.UserResponse;
import com.daengdong.daengdong.entity.User;
import com.daengdong.daengdong.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final DogRepository dogRepository;
    private final DogTagRepository dogTagRepository;
    private final WalkRecordRepository walkRecordRepository;
    private final WalkSessionRepository walkSessionRepository;
    private final WalkPositionRepository walkPositionRepository;
    private final FavoriteHospitalRepository favoriteHospitalRepository;
    private final UserBadgeRepository userBadgeRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final SavedCourseRepository savedCourseRepository;
    private final NotificationSettingRepository notificationSettingRepository;
    private final PushDeviceTokenRepository pushDeviceTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;

    @Transactional(readOnly = true)
    public UserResponse getMyInfo(Long userId) {
        return authService.getMyInfo(userId);
    }

    public UserResponse updateProfile(Long userId, UserProfileUpdateRequest request) {
        User user = findUser(userId);
        if (request.getNickname() != null && !request.getNickname().equals(user.getNickname())) {
            if (userRepository.existsByNickname(request.getNickname())) {
                throw new IllegalArgumentException("이미 사용 중인 닉네임입니다.");
            }
            user.setNickname(request.getNickname());
        }
        if (request.getEmail() != null && !request.getEmail().equals(user.getEmail())) {
            if (userRepository.existsByEmail(request.getEmail())) {
                throw new IllegalArgumentException("이미 사용 중인 이메일입니다.");
            }
            user.setEmail(request.getEmail());
        }
        if (request.getProfileImageUrl() != null) {
            user.setProfileImageUrl(request.getProfileImageUrl());
        }
        if (request.getPrimaryDogId() != null) {
            ensureDogOwner(userId, request.getPrimaryDogId());
            user.setPrimaryDogId(request.getPrimaryDogId());
        }
        return authService.getMyInfo(userId);
    }

    public UserResponse updateNickname(Long userId, NicknameUpdateRequest request) {
        User user = findUser(userId);
        if (!request.getNickname().equals(user.getNickname()) && userRepository.existsByNickname(request.getNickname())) {
            throw new IllegalArgumentException("이미 사용 중인 닉네임입니다.");
        }
        user.setNickname(request.getNickname());
        return authService.getMyInfo(userId);
    }

    public UserResponse updateProfileImage(Long userId, ProfileImageUpdateRequest request) {
        User user = findUser(userId);
        user.setProfileImageUrl(request.getProfileImageUrl());
        return authService.getMyInfo(userId);
    }

    public UserResponse updatePrimaryDog(Long userId, Long dogId) {
        User user = findUser(userId);
        ensureDogOwner(userId, dogId);
        user.setPrimaryDogId(dogId);
        return authService.getMyInfo(userId);
    }

    public void changePassword(Long userId, PasswordChangeRequest request) {
        User user = findUser(userId);
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new IllegalArgumentException("현재 비밀번호가 올바르지 않습니다.");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
    }

    public void deleteMe(Long userId) {
        refreshTokenRepository.deleteByUserId(userId);
        passwordResetTokenRepository.deleteByUserId(userId);
        emailVerificationTokenRepository.deleteByUserId(userId);
        favoriteHospitalRepository.deleteByUserId(userId);
        userBadgeRepository.deleteByUserId(userId);
        savedCourseRepository.deleteByUserId(userId);
        notificationSettingRepository.deleteByUserId(userId);
        pushDeviceTokenRepository.deleteByUserId(userId);
        walkPositionRepository.deleteBySessionUserId(userId);
        walkSessionRepository.deleteByUserId(userId);
        walkRecordRepository.deleteByUserId(userId);
        dogTagRepository.deleteByDogUserId(userId);
        dogRepository.deleteByUserId(userId);
        userRepository.delete(findUser(userId));
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("유저를 찾을 수 없습니다."));
    }

    private void ensureDogOwner(Long userId, Long dogId) {
        dogRepository.findByIdAndUserId(dogId, userId)
                .orElseThrow(() -> new IllegalArgumentException("강아지를 찾을 수 없습니다."));
    }
}
