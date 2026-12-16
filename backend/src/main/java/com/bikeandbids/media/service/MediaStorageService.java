package com.bikeandbids.media.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface MediaStorageService {

    StoredMedia store(MultipartFile file, String folder);

    Resource loadAsResource(String folder, String filename);

    String detectContentType(String filename);

    record StoredMedia(String folder, String filename, String url, String contentType, long sizeBytes) {
    }
}
