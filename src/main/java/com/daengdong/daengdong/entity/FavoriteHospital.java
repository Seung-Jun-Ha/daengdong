package com.daengdong.daengdong.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "favorite_hospitals")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class FavoriteHospital {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 80)
    private String name;

    private String phone;
    private String address;
    private String roadAddress;
    private Double latitude;
    private Double longitude;
    private String externalId;
    private String source;

    @Column(updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
