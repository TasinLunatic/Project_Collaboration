package com.projectkanban.dto.document;

import com.projectkanban.dto.auth.UserSummaryDto;
import com.projectkanban.entity.DocumentCategory;

import java.time.LocalDateTime;

/**
 * Document metadata as exposed by the API. The physical file is only reachable
 * through the authorized download endpoint — never via a public URL.
 */
public record DocumentResponse(
        Long id,
        Long projectId,
        String originalFilename,
        String fileExtension,
        Long fileSize,
        DocumentCategory category,
        String description,
        UserSummaryDto uploadedBy,
        LocalDateTime uploadedAt) {
}
