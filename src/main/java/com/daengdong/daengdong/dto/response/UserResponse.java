package com.daengdong.daengdong.dto.response;

import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

@Getter @Builder
public class UserResponse {
    private Long id;
    private String username;
    private String nickname;
    private String email;
    private Boolean emailVerified;
    private String profileImageUrl;
    private Long primaryDogId;
    private LocalDateTime createdAt;
    private List<DogResponse> dogs;
}
