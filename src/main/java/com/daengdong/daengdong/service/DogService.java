package com.daengdong.daengdong.service;

import com.daengdong.daengdong.dto.request.DogRequest;
import com.daengdong.daengdong.dto.response.DogResponse;
import com.daengdong.daengdong.entity.*;
import com.daengdong.daengdong.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class DogService {

    private final DogRepository dogRepository;
    private final UserRepository userRepository;
    private final DogTagRepository dogTagRepository;
    private final WalkRecordRepository walkRecordRepository;
    private final WalkSessionRepository walkSessionRepository;
    private final WalkPositionRepository walkPositionRepository;
    private final AuthService authService;

    public DogResponse addDog(Long userId, DogRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("유저를 찾을 수 없습니다."));
        Dog.PawSensitivity sensitivity = request.getWeight() != null
                ? Dog.PawSensitivity.fromWeight(request.getWeight()) : Dog.PawSensitivity.MEDIUM;
        Dog dog = Dog.builder()
                .user(user).name(request.getName()).breed(request.getBreed())
                .weight(request.getWeight()).birthDate(request.getBirthDate())
                .gender(request.getGender() != null ? Dog.Gender.valueOf(request.getGender()) : null)
                .isNeutered(request.getIsNeutered()).profileImageUrl(request.getProfileImageUrl())
                .memo(request.getMemo())
                .hasMedicalCondition(request.getHasMedicalCondition())
                .medicalNotes(request.getMedicalNotes())
                .heatSensitive(request.getHeatSensitive())
                .respiratorySensitive(request.getRespiratorySensitive())
                .pawSensitivity(sensitivity)
                .warningTemperature(request.getWarningTemperature() != null ? request.getWarningTemperature() : 50)
                .warningHumidity(request.getWarningHumidity() != null ? request.getWarningHumidity() : 80)
                .warningFineDust(request.getWarningFineDust() != null ? request.getWarningFineDust() : "BAD")
                .build();
        return authService.toDogResponse(dogRepository.save(dog));
    }

    @Transactional(readOnly = true)
    public List<DogResponse> getMyDogs(Long userId) {
        return dogRepository.findByUserId(userId).stream()
                .map(authService::toDogResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public DogResponse getDog(Long userId, Long dogId) {
        return authService.toDogResponse(
                dogRepository.findByIdAndUserId(dogId, userId)
                        .orElseThrow(() -> new IllegalArgumentException("강아지를 찾을 수 없습니다.")));
    }

    public DogResponse updateDog(Long userId, Long dogId, DogRequest request) {
        Dog dog = dogRepository.findByIdAndUserId(dogId, userId)
                .orElseThrow(() -> new IllegalArgumentException("강아지를 찾을 수 없습니다."));
        dog.setName(request.getName());
        dog.setBreed(request.getBreed());
        dog.setWeight(request.getWeight());
        dog.setBirthDate(request.getBirthDate());
        dog.setGender(request.getGender() != null ? Dog.Gender.valueOf(request.getGender()) : null);
        dog.setIsNeutered(request.getIsNeutered());
        dog.setProfileImageUrl(request.getProfileImageUrl());
        dog.setMemo(request.getMemo());
        dog.setHasMedicalCondition(request.getHasMedicalCondition());
        dog.setMedicalNotes(request.getMedicalNotes());
        dog.setHeatSensitive(request.getHeatSensitive());
        dog.setRespiratorySensitive(request.getRespiratorySensitive());
        if (request.getWeight() != null)
            dog.setPawSensitivity(Dog.PawSensitivity.fromWeight(request.getWeight()));
        if (request.getWarningTemperature() != null)
            dog.setWarningTemperature(request.getWarningTemperature());
        if (request.getWarningHumidity() != null)
            dog.setWarningHumidity(request.getWarningHumidity());
        if (request.getWarningFineDust() != null)
            dog.setWarningFineDust(request.getWarningFineDust());
        return authService.toDogResponse(dog);
    }

    public void deleteDog(Long userId, Long dogId) {
        dogRepository.findByIdAndUserId(dogId, userId)
                .orElseThrow(() -> new IllegalArgumentException("강아지를 찾을 수 없습니다."));
        userRepository.findById(userId).ifPresent(user -> {
            if (dogId.equals(user.getPrimaryDogId())) {
                user.setPrimaryDogId(null);
            }
        });
        dogTagRepository.deleteByDogId(dogId);
        walkPositionRepository.deleteBySessionDogId(dogId);
        walkSessionRepository.deleteByDogIdAndUserId(dogId, userId);
        walkRecordRepository.deleteByDogIdAndUserId(dogId, userId);
        dogRepository.deleteByIdAndUserId(dogId, userId);
    }
}
