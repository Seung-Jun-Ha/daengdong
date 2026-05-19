package com.daengdong.daengdong.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "dogs")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Dog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 20)
    private String name;

    @Column(nullable = false, length = 50)
    private String breed;

    private Double weight;
    private LocalDate birthDate;

    @Enumerated(EnumType.STRING)
    private Gender gender;

    private Boolean isNeutered;
    private String profileImageUrl;

    private String memo;
    private Boolean hasMedicalCondition;
    private String medicalNotes;
    private Boolean heatSensitive;
    private Boolean respiratorySensitive;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private PawSensitivity pawSensitivity = PawSensitivity.MEDIUM;

    @Builder.Default
    private Integer warningTemperature = 50;

    @Builder.Default
    private Integer warningHumidity = 80;

    @Builder.Default
    private String warningFineDust = "BAD";

    @Column(updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime updatedAt;

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public enum Gender { MALE, FEMALE }

    public enum PawSensitivity {
        LOW, MEDIUM, HIGH;
        public static PawSensitivity fromWeight(double weight) {
            if (weight <= 5.0) return HIGH;
            if (weight <= 15.0) return MEDIUM;
            return LOW;
        }
    }
}
