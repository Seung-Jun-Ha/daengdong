package com.daengdong.daengdong.service;

import com.daengdong.daengdong.dto.request.DogTagRequest;
import com.daengdong.daengdong.dto.response.DogTagResponse;
import com.daengdong.daengdong.entity.*;
import com.daengdong.daengdong.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class DogTagService {

    private final DogRepository dogRepository;
    private final DogTagRepository dogTagRepository;

    @Transactional(readOnly = true)
    public List<DogTagResponse> getTags(Long userId, Long dogId) {
        ensureDogOwner(userId, dogId);
        return dogTagRepository.findByDogIdOrderByCreatedAtAsc(dogId).stream()
                .map(this::toResponse)
                .toList();
    }

    public DogTagResponse addTag(Long userId, Long dogId, DogTagRequest request) {
        Dog dog = ensureDogOwner(userId, dogId);
        DogTag tag = DogTag.builder()
                .dog(dog)
                .name(request.getName())
                .color(request.getColor())
                .build();
        return toResponse(dogTagRepository.save(tag));
    }

    public DogTagResponse updateTag(Long userId, Long dogId, Long tagId, DogTagRequest request) {
        ensureDogOwner(userId, dogId);
        DogTag tag = dogTagRepository.findByIdAndDogId(tagId, dogId)
                .orElseThrow(() -> new IllegalArgumentException("태그를 찾을 수 없습니다."));
        tag.setName(request.getName());
        tag.setColor(request.getColor());
        return toResponse(tag);
    }

    public void deleteTag(Long userId, Long dogId, Long tagId) {
        ensureDogOwner(userId, dogId);
        DogTag tag = dogTagRepository.findByIdAndDogId(tagId, dogId)
                .orElseThrow(() -> new IllegalArgumentException("태그를 찾을 수 없습니다."));
        dogTagRepository.delete(tag);
    }

    private Dog ensureDogOwner(Long userId, Long dogId) {
        return dogRepository.findByIdAndUserId(dogId, userId)
                .orElseThrow(() -> new IllegalArgumentException("강아지를 찾을 수 없습니다."));
    }

    private DogTagResponse toResponse(DogTag tag) {
        return DogTagResponse.builder()
                .id(tag.getId())
                .name(tag.getName())
                .color(tag.getColor())
                .createdAt(tag.getCreatedAt())
                .build();
    }
}
