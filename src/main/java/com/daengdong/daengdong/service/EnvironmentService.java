package com.daengdong.daengdong.service;

import com.daengdong.daengdong.dto.response.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class EnvironmentService {

    @Value("${kakao.api-key:}")
    private String kakaoApiKey;

    private final RestTemplate restTemplate;

    // ================================================================
    // 날씨 (Mock)
    // ================================================================
    public EnvironmentResponse getWeather(Double lat, Double lng) {
        double temperature = 27.0 + pseudo(lat, lng, 4.0);
        int humidity = (int) Math.round(55 + pseudo(lng, lat, 25));
        double windSpeed = round1(1.0 + pseudo(lat + lng, lng, 3));
        double insolation = round1(0.6 + pseudo(lat, lng, 0.4));
        double ground = calculateGroundTemperature(temperature, insolation, "ASPHALT");
        int fineDustValue = 25 + (int) pseudo(lat * 2, lng * 2, 55);
        return EnvironmentResponse.builder()
                .latitude(lat)
                .longitude(lng)
                .temperature(round1(temperature))
                .humidity(humidity)
                .windSpeed(windSpeed)
                .fineDust(toFineDustLevel(fineDustValue))
                .fineDustValue(fineDustValue)
                .insolation(insolation)
                .groundTemperature(ground)
                .material("ASPHALT")
                .riskScore(calculateRiskScore(ground, humidity, fineDustValue))
                .riskLevel(toRiskLevel(calculateRiskScore(ground, humidity, fineDustValue)))
                .source("MOCK")
                .build();
    }

    // ================================================================
    // 지면 온도 계산 (공식)
    // ================================================================
    public EnvironmentResponse getGroundTemperature(Double airTemperature, Double insolation, String material) {
        String selectedMaterial = material == null || material.isBlank() ? "ASPHALT" : material.toUpperCase();
        double ground = calculateGroundTemperature(airTemperature, insolation, selectedMaterial);
        return EnvironmentResponse.builder()
                .temperature(airTemperature)
                .insolation(insolation)
                .material(selectedMaterial)
                .groundTemperature(ground)
                .riskScore(calculateRiskScore(ground, 60, 35))
                .riskLevel(toRiskLevel(calculateRiskScore(ground, 60, 35)))
                .source("FORMULA")
                .build();
    }

    // ================================================================
    // 미세먼지 (Mock)
    // ================================================================
    public EnvironmentResponse getFineDust(Double lat, Double lng) {
        int value = 25 + (int) pseudo(lat * 2, lng * 2, 55);
        return EnvironmentResponse.builder()
                .latitude(lat)
                .longitude(lng)
                .fineDustValue(value)
                .fineDust(toFineDustLevel(value))
                .source("MOCK")
                .build();
    }

    // ================================================================
    // 주변 동물병원 - 카카오 API 우선, 실패 시 Mock
    // ================================================================
    public List<HospitalResponse> getNearbyHospitals(Double lat, Double lng) {
        if (isKakaoEnabled()) {
            try {
                List<HospitalResponse> result = fetchKakaoHospitals(lat, lng);
                if (!result.isEmpty()) return result;
            } catch (Exception e) {
                log.warn("카카오 병원 API 실패, Mock 사용: {}", e.getMessage());
            }
        }
        return mockHospitals(lat, lng);
    }

    // ================================================================
    // 주변 산책 가능 장소 (공원/산책로) - CourseService에서 사용
    // 카카오 장소 카테고리 AT4(관광명소/공원) 기반으로 실제 장소만 가져옴
    // ================================================================
    public List<KakaoDocument> getNearbyWalkableSpots(Double lat, Double lng) {
        if (!isKakaoEnabled()) {
            log.info("카카오 API 키 미설정 - 산책 가능 장소 조회 불가");
            return List.of();
        }
        try {
            // 1차: 공원 카테고리(AT4) 검색
            String parkUrl = buildCategoryUrl("AT4", lat, lng, 2000);
            KakaoPlaceResponse response = callKakao(parkUrl);

            if (!response.getDocuments().isEmpty()) {
                log.info("카카오 공원 {}개 발견 (lat={}, lng={})", response.getDocuments().size(), lat, lng);
                return response.getDocuments();
            }

            // 2차: 공원 없으면 "산책로" 키워드 검색
            String keywordUrl = "https://dapi.kakao.com/v2/local/search/keyword.json"
                    + "?query=산책로&x=" + lng + "&y=" + lat
                    + "&radius=2000&sort=distance";
            KakaoPlaceResponse fallback = callKakao(keywordUrl);
            log.info("카카오 산책로 키워드 {}개 발견", fallback.getDocuments().size());
            return fallback.getDocuments();

        } catch (Exception e) {
            log.warn("카카오 산책 장소 API 실패: {}", e.getMessage());
            return List.of();
        }
    }

    // ================================================================
    // Private - 카카오 API 호출
    // ================================================================
    private boolean isKakaoEnabled() {
        return kakaoApiKey != null && !kakaoApiKey.isBlank();
    }

    private List<HospitalResponse> fetchKakaoHospitals(Double lat, Double lng) {
        // OL7 = 동물병원
        String url = buildCategoryUrl("OL7", lat, lng, 3000);
        KakaoPlaceResponse response = callKakao(url);
        return response.getDocuments().stream()
                .map(doc -> HospitalResponse.builder()
                        .name(doc.getPlaceName())
                        .phone(doc.getPhone())
                        .address(doc.getAddressName())
                        .roadAddress(doc.getRoadAddressName())
                        .latitude(parseDouble(doc.getY()))
                        .longitude(parseDouble(doc.getX()))
                        .distanceMeters(parseDouble(doc.getDistance()))
                        .openNow(null) // 카카오 카테고리 API는 영업 여부 미제공
                        .source("KAKAO")
                        .externalId(doc.getId())
                        .build())
                .toList();
    }

    private String buildCategoryUrl(String categoryCode, Double lat, Double lng, int radius) {
        return "https://dapi.kakao.com/v2/local/search/category.json"
                + "?category_group_code=" + categoryCode
                + "&x=" + lng + "&y=" + lat
                + "&radius=" + radius
                + "&sort=distance";
    }

    private KakaoPlaceResponse callKakao(String url) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "KakaoAK " + kakaoApiKey);
        ResponseEntity<KakaoPlaceResponse> response = restTemplate.exchange(
                url, HttpMethod.GET,
                new HttpEntity<>(headers),
                KakaoPlaceResponse.class);
        return response.getBody() != null ? response.getBody() : new KakaoPlaceResponse();
    }

    private double parseDouble(String value) {
        try {
            return value != null ? Double.parseDouble(value) : 0.0;
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    // ================================================================
    // Private - Mock 데이터 (API 키 없을 때 fallback)
    // ================================================================
    private List<HospitalResponse> mockHospitals(Double lat, Double lng) {
        return List.of(
                hospital("24시 댕동 동물병원", "042-000-0001", lat + 0.003, lng + 0.002, 420, "mock-1"),
                hospital("우리동네 동물메디컬센터", "042-000-0002", lat - 0.004, lng + 0.001, 680, "mock-2"),
                hospital("펫케어 응급동물병원", "042-000-0003", lat + 0.001, lng - 0.005, 910, "mock-3")
        );
    }

    private HospitalResponse hospital(String name, String phone, double lat, double lng,
                                       double distance, String externalId) {
        return HospitalResponse.builder()
                .name(name).phone(phone)
                .address("대전광역시 샘플 주소")
                .roadAddress("대전광역시 샘플로 1")
                .latitude(round6(lat)).longitude(round6(lng))
                .distanceMeters(distance)
                .openNow(true)
                .source("MOCK").externalId(externalId)
                .build();
    }

    // ================================================================
    // Private - 계산 로직
    // ================================================================
    private double calculateGroundTemperature(double airTemperature, double insolation, String material) {
        double coefficient = switch (material == null ? "ASPHALT" : material.toUpperCase()) {
            case "GRASS" -> 8.0;
            case "SOIL" -> 11.0;
            case "BLOCK", "PAVER" -> 15.0;
            default -> 20.0;
        };
        return round1(airTemperature + insolation * coefficient);
    }

    private int calculateRiskScore(double groundTemperature, int humidity, int fineDustValue) {
        int groundScore = (int) Math.min(60, Math.max(0, (groundTemperature - 25) * 2));
        int humidityScore = Math.max(0, humidity - 60);
        int dustScore = Math.min(30, fineDustValue / 3);
        return Math.min(100, groundScore + humidityScore + dustScore);
    }

    private String toRiskLevel(int score) {
        if (score >= 70) return "DANGER";
        if (score >= 40) return "CAUTION";
        return "SAFE";
    }

    private String toFineDustLevel(int value) {
        if (value <= 30) return "GOOD";
        if (value <= 80) return "NORMAL";
        if (value <= 150) return "BAD";
        return "VERY_BAD";
    }

    private double pseudo(double a, double b, double scale) {
        return Math.abs(Math.sin(a * 12.9898 + b * 78.233)) * scale;
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private double round6(double value) {
        return Math.round(value * 1_000_000.0) / 1_000_000.0;
    }

    // ================================================================
    // Kakao API 응답 DTO (inner class)
    // ================================================================
    @Getter
    @NoArgsConstructor
    public static class KakaoPlaceResponse {
        private List<KakaoDocument> documents = List.of();
    }

    @Getter
    @NoArgsConstructor
    public static class KakaoDocument {
        @JsonProperty("id")               private String id;
        @JsonProperty("place_name")       private String placeName;
        @JsonProperty("phone")            private String phone;
        @JsonProperty("address_name")     private String addressName;
        @JsonProperty("road_address_name") private String roadAddressName;
        @JsonProperty("x")                private String x;          // 경도(lng)
        @JsonProperty("y")                private String y;          // 위도(lat)
        @JsonProperty("distance")         private String distance;   // 단위: 미터
        @JsonProperty("place_url")        private String placeUrl;
        @JsonProperty("category_name")    private String categoryName;
    }
}