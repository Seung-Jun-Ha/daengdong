package com.daengdong.daengdong.dto.response;

import lombok.*;
import java.util.List;

@Getter @Builder
public class AuthResponse {
    private String accessToken;
    private String refreshToken;
    private String tokenType;
    private Long expiresIn;
    private Long userId;
    private String username;
    private String nickname;
    private String email;
    private Boolean emailVerified;
    private String profileImageUrl;
    private Long primaryDogId;
    private List<DogResponse> dogs;
}
