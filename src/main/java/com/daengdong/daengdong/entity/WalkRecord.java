package com.daengdong.daengdong.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "walk_records")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class WalkRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dog_id", nullable = false)
    private Dog dog;

    @Column(nullable = false)
    private LocalDateTime startedAt;

    @Column(nullable = false)
    private LocalDateTime endedAt;

    @Column(nullable = false)
    private Long durationSeconds;

    @Column(nullable = false)
    private Double distanceMeters;

    private Integer score;
    private String courseName;
    private String memo;

    private Double temperature;
    private Integer humidity;
    private String fineDust;
    private Double groundTemperature;
    private Double windSpeed;
    private String weatherDescription;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String courseJson;

    @Column(nullable = false)
    @Builder.Default
    private boolean bookmarked = false;

    @Column(updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime updatedAt;

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
