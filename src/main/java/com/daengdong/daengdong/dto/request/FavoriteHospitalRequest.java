package com.daengdong.daengdong.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter @Setter
public class FavoriteHospitalRequest {
    @NotBlank
    @Size(max = 80, message = "병원명은 80자 이하여야 합니다")
    private String name;

    private String phone;
    private String address;
    private String roadAddress;
    private Double latitude;
    private Double longitude;
    private String externalId;
    private String source;
}
