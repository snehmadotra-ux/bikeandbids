package com.bikeandbids.media.dto;

import com.bikeandbids.media.service.MediaStorageService;

public record MediaUploadResponse(
        String folder,
        String filename,
        String url,
        String contentType,
        long sizeBytes
) {
    public static MediaUploadResponse from(MediaStorageService.StoredMedia media) {
        return new MediaUploadResponse(
                media.folder(),
                media.filename(),
                media.url(),
                media.contentType(),
                media.sizeBytes()
        );
    }
}
