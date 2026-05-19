package com.daengdong.daengdong.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "saved_courses")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class SavedCourse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dog_id")
    private Dog dog;

    @Column(nullable = false, length = 80)
    private String name;

    private Double distanceMeters;
    private Integer shadeScore;
    private Integer safetyScore;
    private String crowdLevel;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String courseJson;

    @Column(nullable = false)
    @Builder.Default
    private boolean bookmarked = false;

    @Column(updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
