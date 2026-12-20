package com.projectkanban.controller;

import com.projectkanban.dto.document.DocumentResponse;
import com.projectkanban.entity.DocumentCategory;
import com.projectkanban.service.DocumentService;
import com.projectkanban.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Size;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Validated
@Tag(name = "Documents", description = "Project document archiving: upload, list, download, delete")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping(value = "/projects/{projectId}/documents",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Upload a project document (Team Leader or Member)")
    public DocumentResponse upload(
            @PathVariable Long projectId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) DocumentCategory category,
            @RequestParam(required = false)
            @Size(max = 1000, message = "Description must be at most 1000 characters")
            String description) {
        return documentService.upload(projectId, SecurityUtils.currentUserId(),
                file, category, description);
    }

    @GetMapping("/projects/{projectId}/documents")
    @Operation(summary = "List project documents, optionally filtered by category (participants only)")
    public List<DocumentResponse> list(@PathVariable Long projectId,
                                       @RequestParam(required = false) DocumentCategory category) {
        return documentService.list(projectId, SecurityUtils.currentUserId(), category);
    }

    @GetMapping("/documents/{documentId}")
    @Operation(summary = "Document metadata (participants only)")
    public DocumentResponse get(@PathVariable Long documentId) {
        return documentService.get(documentId, SecurityUtils.currentUserId());
    }

    /**
     * Authorized download streamed from the backend — the uploads directory
     * is never exposed publicly, and the original filename is returned via a
     * properly encoded Content-Disposition header.
     */
    @GetMapping("/documents/{documentId}/download")
    @Operation(summary = "Download the file (project participants only)")
    public ResponseEntity<Resource> download(@PathVariable Long documentId) {
        DocumentService.DownloadResult result =
                documentService.download(documentId, SecurityUtils.currentUserId());

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(result.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(result.originalFilename(), StandardCharsets.UTF_8)
                                .build().toString())
                .body(result.resource());
    }

    @DeleteMapping("/documents/{documentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a document incl. its physical file (Team Leader only)")
    public void delete(@PathVariable Long documentId) {
        documentService.delete(documentId, SecurityUtils.currentUserId());
    }
}
