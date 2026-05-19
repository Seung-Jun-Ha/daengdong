package com.daengdong.daengdong.controller;

import com.daengdong.daengdong.dto.response.*;
import com.daengdong.daengdong.service.EnvironmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/hospitals")
@RequiredArgsConstructor
public class HospitalController {

    private final EnvironmentService environmentService;

    @GetMapping("/nearby")
    public ResponseEntity<ApiResponse<List<HospitalResponse>>> nearby(
            @RequestParam Double lat,
            @RequestParam Double lng) {
        return ResponseEntity.ok(ApiResponse.ok("주변 동물병원 조회 성공", environmentService.getNearbyHospitals(lat, lng)));
    }
}
