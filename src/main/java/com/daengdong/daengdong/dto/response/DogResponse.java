package com.daengdong.daengdong.dto.response;

import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter @Builder
public class DogResponse {
    private Long id;
    private String name;
    private String breed;
    private Double weight;
    private LocalDate birthDate;
    private String gender;
    private Boolean isNeutered;
    private String profileImageUrl;
    private String memo;
    private Boolean hasMedicalCondition;
    private String medicalNotes;
    private Boolean heatSensitive;
    private Boolean respiratorySensitive;
    private String pawSensitivity;
    private Integer warningTemperature;
    private Integer warningHumidity;
    private String warningFineDust;
    private LocalDateTime createdAt;
}
