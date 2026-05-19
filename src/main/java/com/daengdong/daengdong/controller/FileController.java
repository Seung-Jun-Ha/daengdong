package com.daengdong.daengdong.controller;

import com.daengdong.daengdong.dto.response.*;
import com.daengdong.daengdong.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final FileStorageService fileStorageService;

    @PostMapping("/images")
    public ResponseEntity<ApiResponse<FileUploadResponse>> uploadImage(@RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.ok("이미지 업로드 성공", fileStorageService.storeImage(file)));
    }
}
