package com.daengdong.daengdong.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;
import java.time.LocalDate;

@Getter @Setter
public class DogRequest {
    @NotBlank(message = "강아지 이름은 필수입니다")
    @Size(max = 20, message = "강아지 이름은 20자 이하여야 합니다")
    private String name;

    @NotBlank(message = "견종은 필수입니다")
    @Size(max = 50, message = "견종은 50자 이하여야 합니다")
    private String breed;

    private Double weight;
    private LocalDate birthDate;
    private String gender;
    private Boolean isNeutered;
    private String profileImageUrl;
    private Integer warningTemperature;
    private Integer warningHumidity;
    private String warningFineDust;
    private String memo;
    private Boolean hasMedicalCondition;
    private String medicalNotes;
    private Boolean heatSensitive;
    private Boolean respiratorySensitive;
}
