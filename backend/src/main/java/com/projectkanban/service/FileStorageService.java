package com.projectkanban.service;

import com.projectkanban.entity.Document;
import com.projectkanban.exception.BadRequestException;
import com.projectkanban.exception.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Physical file storage for project documents.
 *
 * <p>Files live OUTSIDE any publicly served directory (default backend/uploads,
 * configurable via FILE_STORAGE_PATH). The stored filename is a server-
 * generated UUID — the client's filename is never used as a filesystem path,
 * so path traversal is impossible by construction. Extension whitelist and
 * size cap are enforced here (not just in the frontend).</p>
 */
@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);

    /** Profile pictures: images only (kept separate from project documents). */
    private static final Set<String> AVATAR_EXTENSIONS = Set.of("png", "jpg", "jpeg");

    private final Path storageRoot;
    private final long maxSizeBytes;
    private final Set<String> allowedExtensions;
    private final long maxAvatarSizeBytes;

    public FileStorageService(@Value("${app.file-storage-path}") String storagePath,
                              @Value("${app.upload.max-size-bytes}") long maxSizeBytes,
                              @Value("${app.upload.allowed-extensions}") String allowedExtensions,
                              @Value("${app.upload.max-avatar-size-bytes:2097152}") long maxAvatarSizeBytes) {
        this.storageRoot = Paths.get(storagePath).toAbsolutePath().normalize();
        this.maxSizeBytes = maxSizeBytes;
        this.allowedExtensions = Stream.of(allowedExtensions.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(String::toLowerCase)
                .collect(Collectors.toSet());
        this.maxAvatarSizeBytes = maxAvatarSizeBytes;
    }

    public Path getStorageRoot() {
        return storageRoot;
    }

    public long getMaxSizeBytes() {
        return maxSizeBytes;
    }

    public Set<String> getAllowedExtensions() {
        return allowedExtensions;
    }

    /** Validates the upload and writes it under {root}/{projectId}/{uuid}.{ext}. */
    public StoredFile validateAndStore(Long projectId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Uploaded file is empty");
        }

        String originalFilename = sanitizeOriginalName(file.getOriginalFilename());
        String extension = extensionOf(originalFilename);
        if (!allowedExtensions.contains(extension)) {
            throw new BadRequestException("File type '." + extension + "' is not allowed. "
                    + "Allowed extensions: " + String.join(", ", allowedExtensions));
        }
        if (file.getSize() > maxSizeBytes) {
            throw new BadRequestException("File size exceeds the maximum allowed size of "
                    + formatLimit(maxSizeBytes));
        }

        String storedFilename = UUID.randomUUID() + "." + extension;
        Path directory = storageRoot.resolve(String.valueOf(projectId));
        try {
            Files.createDirectories(directory);
            Path target = directory.resolve(storedFilename).normalize();
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target);
            }
            return new StoredFile(originalFilename, storedFilename,
                    projectId + "/" + storedFilename, file.getSize(), extension);
        } catch (IOException e) {
            throw new IllegalStateException("Could not store the uploaded file", e);
        }
    }

    /** Loads a stored file for download; 404 when the physical file is missing. */
    public Resource load(String storagePath) {
        Path path = resolve(storagePath);
        if (!Files.exists(path)) {
            throw new NotFoundException("Stored file not found");
        }
        return new FileSystemResource(path);
    }

    /**
     * Stores (or replaces) a user's profile picture under
     * {root}/avatars/{userId}.{ext} — the fixed name means uploading a new
     * picture replaces the old file atomically.
     */
    public StoredFile validateAndStoreAvatar(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Uploaded image is empty");
        }
        String originalFilename = sanitizeOriginalName(file.getOriginalFilename());
        String extension = extensionOf(originalFilename);
        if (!AVATAR_EXTENSIONS.contains(extension)) {
            throw new BadRequestException(
                    "Profile picture must be a PNG, JPG or JPEG image");
        }
        if (file.getSize() > maxAvatarSizeBytes) {
            throw new BadRequestException("Profile picture exceeds the maximum size of "
                    + formatLimit(maxAvatarSizeBytes));
        }

        String storedFilename = userId + "." + extension;
        Path directory = storageRoot.resolve("avatars");
        try {
            Files.createDirectories(directory);
            Path target = directory.resolve(storedFilename).normalize();
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return new StoredFile(originalFilename, storedFilename,
                    "avatars/" + storedFilename, file.getSize(), extension);
        } catch (IOException e) {
            throw new IllegalStateException("Could not store the profile picture", e);
        }
    }

    /** Deletes one physical file (best effort — metadata cleanup happens in the service). */
    public void delete(String storagePath) {
        try {
            Files.deleteIfExists(resolve(storagePath));
        } catch (IOException e) {
            log.warn("Could not delete physical file {}: {}", storagePath, e.getMessage());
        }
    }

    /** Resolves a stored (server-generated) relative path against the root. */
    public Path resolve(String storagePath) {
        return storageRoot.resolve(storagePath).normalize();
    }

    /**
     * Deletes the physical files of a project's documents.
     * Called BEFORE deleting a project so no orphaned files remain.
     */
    public void deleteAllForProject(List<Document> documents) {
        for (Document document : documents) {
            delete(document.getStoragePath());
        }
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------

    private String sanitizeOriginalName(String name) {
        if (name == null || name.isBlank()) {
            return "unnamed";
        }
        String cleaned = name.replaceAll("[\\\\/]", "_").trim();
        if (cleaned.length() > 255) {
            cleaned = cleaned.substring(0, 255);
        }
        return cleaned.isBlank() ? "unnamed" : cleaned;
    }

    private String extensionOf(String name) {
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            return "";
        }
        return name.substring(dot + 1).toLowerCase();
    }

    private String formatLimit(long bytes) {
        return bytes >= 1024 * 1024 ? (bytes / (1024 * 1024)) + " MB" : (bytes / 1024) + " KB";
    }

    /** Result of a successful store operation (feeds the documents table). */
    public record StoredFile(String originalFilename, String storedFilename,
                             String storagePath, long size, String extension) {
    }
}
