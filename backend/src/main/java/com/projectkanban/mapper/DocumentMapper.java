package com.projectkanban.mapper;

import com.projectkanban.dto.document.DocumentResponse;
import com.projectkanban.entity.Document;

/** Document entity -> API DTO. */
public final class DocumentMapper {

    private DocumentMapper() {
    }

    public static DocumentResponse toResponse(Document document) {
        return new DocumentResponse(
                document.getId(),
                document.getProject().getId(),
                document.getOriginalFilename(),
                document.getFileExtension(),
                document.getFileSize(),
                document.getCategory(),
                document.getDescription(),
                UserMapper.toSummary(document.getUploadedBy()),
                document.getUploadedAt());
    }
}
