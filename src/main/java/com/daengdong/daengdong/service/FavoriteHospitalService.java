package com.daengdong.daengdong.service;

import com.daengdong.daengdong.dto.request.FavoriteHospitalRequest;
import com.daengdong.daengdong.dto.response.FavoriteHospitalResponse;
import com.daengdong.daengdong.entity.*;
import com.daengdong.daengdong.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class FavoriteHospitalService {

    private final FavoriteHospitalRepository favoriteHospitalRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<FavoriteHospitalResponse> getFavorites(Long userId) {
        return favoriteHospitalRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    public FavoriteHospitalResponse addFavorite(Long userId, FavoriteHospitalRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("유저를 찾을 수 없습니다."));
        FavoriteHospital hospital = FavoriteHospital.builder()
                .user(user)
                .name(request.getName())
                .phone(request.getPhone())
                .address(request.getAddress())
                .roadAddress(request.getRoadAddress())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .externalId(request.getExternalId())
                .source(request.getSource())
                .build();
        return toResponse(favoriteHospitalRepository.save(hospital));
    }

    public FavoriteHospitalResponse updateFavorite(Long userId, Long hospitalId, FavoriteHospitalRequest request) {
        FavoriteHospital hospital = findOwned(userId, hospitalId);
        hospital.setName(request.getName());
        hospital.setPhone(request.getPhone());
        hospital.setAddress(request.getAddress());
        hospital.setRoadAddress(request.getRoadAddress());
        hospital.setLatitude(request.getLatitude());
        hospital.setLongitude(request.getLongitude());
        hospital.setExternalId(request.getExternalId());
        hospital.setSource(request.getSource());
        return toResponse(hospital);
    }

    public void deleteFavorite(Long userId, Long hospitalId) {
        favoriteHospitalRepository.delete(findOwned(userId, hospitalId));
    }

    private FavoriteHospital findOwned(Long userId, Long hospitalId) {
        return favoriteHospitalRepository.findByIdAndUserId(hospitalId, userId)
                .orElseThrow(() -> new IllegalArgumentException("즐겨찾기 병원을 찾을 수 없습니다."));
    }

    private FavoriteHospitalResponse toResponse(FavoriteHospital hospital) {
        return FavoriteHospitalResponse.builder()
                .id(hospital.getId())
                .name(hospital.getName())
                .phone(hospital.getPhone())
                .address(hospital.getAddress())
                .roadAddress(hospital.getRoadAddress())
                .latitude(hospital.getLatitude())
                .longitude(hospital.getLongitude())
                .externalId(hospital.getExternalId())
                .source(hospital.getSource())
                .createdAt(hospital.getCreatedAt())
                .build();
    }
}
