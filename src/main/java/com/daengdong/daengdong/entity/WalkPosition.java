package com.daengdong.daengdong.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "walk_positions")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class WalkPosition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private WalkSession session;

    @Column(nullable = false)
    private Double lat;

    @Column(nullable = false)
    private Double lng;

    @Column(nullable = false)
    private LocalDateTime recordedAt;

    private Double distanceFromPreviousMeters;
    private Double groundTemperature;
    private String note;
}
