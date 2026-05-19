package com.daengdong.daengdong.dto.response;

import lombok.*;

@Getter @Builder
public class FileUploadResponse {
    private String originalFileName;
    private String storedFileName;
    private String url;
    private String contentType;
    private Long size;
}
