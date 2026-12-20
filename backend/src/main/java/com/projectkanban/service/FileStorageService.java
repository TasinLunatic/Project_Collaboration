package com.projectkanban.service;

import com.projectkanban.entity.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/**
 * Physical file storage for project documents.
 *
 * <p>Files live OUTSIDE any publicly served directory (default backend/uploads,
 * configurable via FILE_STORAGE_PATH). Stored filenames are server-generated
 * UUIDs, so no user input is ever used as a filesystem path (no path
 * traversal). Upload/download methods are added with the document module.</p>
 */
@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);

    private final Path storageRoot;

    public FileStorageService(@Value("${app.file-storage-path}") String storagePath) {
        this.storageRoot = Paths.get(storagePath).toAbsolutePath().normalize();
    }

    public Path getStorageRoot() {
        return storageRoot;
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
            try {
                Files.deleteIfExists(resolve(document.getStoragePath()));
            } catch (IOException e) {
                log.warn("Could not delete physical file {} for document {}: {}",
                        document.getStoragePath(), document.getId(), e.getMessage());
            }
        }
    }
}
