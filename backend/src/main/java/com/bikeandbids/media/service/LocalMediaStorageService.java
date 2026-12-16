package com.bikeandbids.media.service;

import com.bikeandbids.common.exception.BusinessRuleException;
import com.bikeandbids.common.exception.ResourceNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class LocalMediaStorageService implements MediaStorageService {

    private static final Set<String> ALLOWED_FOLDERS = Set.of("listings", "inspections");
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "mp4");

    private final Path storageRoot;

    public LocalMediaStorageService(Path mediaStorageRoot) {
        this.storageRoot = mediaStorageRoot;
    }

    @Override
    public StoredMedia store(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("Uploaded file must not be empty");
        }
        String normalizedFolder = normalizeFolder(folder);
        String extension = extractSafeExtension(file.getOriginalFilename());
        String filename = UUID.randomUUID() + "." + extension;

        Path folderDir = resolveSafeFolder(normalizedFolder);
        Path target = folderDir.resolve(filename).normalize();
        if (!target.startsWith(folderDir)) {
            throw new BusinessRuleException("Invalid media target path");
        }

        try {
            Files.createDirectories(folderDir);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded media file", ex);
        }

        String contentType = file.getContentType() != null
                ? file.getContentType()
                : detectContentType(filename);
        String url = "/api/v1/media/" + normalizedFolder + "/" + filename;
        return new StoredMedia(normalizedFolder, filename, url, contentType, file.getSize());
    }

    @Override
    public Resource loadAsResource(String folder, String filename) {
        String normalizedFolder = normalizeFolder(folder);
        if (filename == null || filename.isBlank() || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            throw new BusinessRuleException("Invalid media filename");
        }
        Path folderDir = resolveSafeFolder(normalizedFolder);
        Path filePath = folderDir.resolve(filename).normalize();
        if (!filePath.startsWith(folderDir) || !Files.exists(filePath)) {
            throw new ResourceNotFoundException("Media file not found");
        }
        try {
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Media file not readable");
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Media file not found");
        }
    }

    @Override
    public String detectContentType(String filename) {
        String lower = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        if (lower.endsWith(".mp4")) {
            return "video/mp4";
        }
        return "image/jpeg";
    }

    private String normalizeFolder(String folder) {
        String candidate = folder == null ? "listings" : folder.trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_FOLDERS.contains(candidate)) {
            throw new BusinessRuleException("Unsupported media folder: " + candidate);
        }
        return candidate;
    }

    private Path resolveSafeFolder(String normalizedFolder) {
        Path resolved = storageRoot.resolve(normalizedFolder).normalize();
        if (!resolved.startsWith(storageRoot)) {
            throw new BusinessRuleException("Invalid media directory");
        }
        return resolved;
    }

    private String extractSafeExtension(String originalFilename) {
        if (originalFilename == null || !originalFilename.contains(".")) {
            throw new BusinessRuleException("Uploaded file must include a valid extension (jpg, jpeg, png, webp, mp4)");
        }
        String ext = originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BusinessRuleException("Unsupported media file type: " + ext);
        }
        return ext;
    }
}
