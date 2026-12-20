package com.projectkanban.service;

import com.projectkanban.dto.document.DocumentResponse;
import com.projectkanban.entity.Document;
import com.projectkanban.entity.DocumentCategory;
import com.projectkanban.entity.ProjectMember;
import com.projectkanban.exception.NotFoundException;
import com.projectkanban.mapper.DocumentMapper;
import com.projectkanban.repository.DocumentRepository;
import com.projectkanban.util.MimeTypes;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Project document archiving: upload (leader/member), list, metadata,
 * authorized download (all participants), delete (leader only).
 * Physical files are managed by {@link FileStorageService}.
 */
@Service
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final PermissionService permissionService;
    private final FileStorageService fileStorageService;

    public DocumentService(DocumentRepository documentRepository,
                           PermissionService permissionService,
                           FileStorageService fileStorageService) {
        this.documentRepository = documentRepository;
        this.permissionService = permissionService;
        this.fileStorageService = fileStorageService;
    }

    @Transactional
    public DocumentResponse upload(Long projectId, Long userId, MultipartFile file,
                                   DocumentCategory category, String description) {
        // Team Leaders and Members upload; advisors get 403.
        ProjectMember membership = permissionService.requireLeaderOrMember(projectId, userId);

        FileStorageService.StoredFile stored = fileStorageService.validateAndStore(projectId, file);

        Document document = new Document();
        document.setProject(membership.getProject());
        document.setUploadedBy(membership.getUser());
        document.setOriginalFilename(stored.originalFilename());
        document.setStoredFilename(stored.storedFilename());
        document.setStoragePath(stored.storagePath());
        document.setCategory(category == null ? DocumentCategory.OTHER : category);
        document.setFileExtension(stored.extension());
        document.setFileSize(stored.size());
        document.setDescription(description);
        documentRepository.save(document);

        return DocumentMapper.toResponse(document);
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> list(Long projectId, Long userId, DocumentCategory category) {
        permissionService.requireParticipant(projectId, userId);
        List<Document> documents = category == null
                ? documentRepository.findByProjectIdOrderByUploadedAtDesc(projectId)
                : documentRepository.findByProjectIdAndCategoryOrderByUploadedAtDesc(projectId, category);
        return documents.stream().map(DocumentMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public DocumentResponse get(Long documentId, Long userId) {
        Document document = requireDocument(documentId);
        permissionService.requireParticipant(document.getProject().getId(), userId);
        return DocumentMapper.toResponse(document);
    }

    /**
     * Authorized download: participants of the document's project only.
     * The uploads directory is never exposed through a public URL.
     */
    @Transactional(readOnly = true)
    public DownloadResult download(Long documentId, Long userId) {
        Document document = requireDocument(documentId);
        permissionService.requireParticipant(document.getProject().getId(), userId);

        Resource resource = fileStorageService.load(document.getStoragePath());
        return new DownloadResult(resource, document.getOriginalFilename(),
                MimeTypes.forExtension(document.getFileExtension()));
    }

    @Transactional
    public void delete(Long documentId, Long userId) {
        Document document = requireDocument(documentId);
        permissionService.requireLeader(document.getProject().getId(), userId);

        // Physical file first, then the metadata row (feedback cascades via FK).
        fileStorageService.delete(document.getStoragePath());
        documentRepository.delete(document);
    }

    private Document requireDocument(Long documentId) {
        return documentRepository.findById(documentId)
                .orElseThrow(() -> new NotFoundException("Document not found"));
    }

    /** Internal download result handed to the controller for the HTTP response. */
    public record DownloadResult(Resource resource, String originalFilename, String contentType) {
    }
}
