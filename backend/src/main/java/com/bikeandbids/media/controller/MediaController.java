package com.bikeandbids.media.controller;

import com.bikeandbids.common.dto.ApiResponse;
import com.bikeandbids.media.dto.MediaUploadResponse;
import com.bikeandbids.media.service.MediaStorageService;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/media")
public class MediaController {

    private final MediaStorageService mediaStorageService;

    public MediaController(MediaStorageService mediaStorageService) {
        this.mediaStorageService = mediaStorageService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('SELLER', 'MECHANIC', 'ADMIN')")
    public ApiResponse<MediaUploadResponse> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(name = "folder", defaultValue = "listings") String folder
    ) {
        MediaStorageService.StoredMedia stored = mediaStorageService.store(file, folder);
        return ApiResponse.ok("Media uploaded", MediaUploadResponse.from(stored));
    }

    @GetMapping("/{folder}/{filename}")
    public ResponseEntity<Resource> serve(
            @PathVariable String folder,
            @PathVariable String filename
    ) {
        Resource resource = mediaStorageService.loadAsResource(folder, filename);
        String contentType = mediaStorageService.detectContentType(filename);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .body(resource);
    }
}
