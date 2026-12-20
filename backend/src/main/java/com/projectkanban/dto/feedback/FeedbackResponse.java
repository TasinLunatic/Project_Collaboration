package com.projectkanban.dto.feedback;

import com.projectkanban.dto.auth.UserSummaryDto;

import java.time.LocalDateTime;

/** One advisor comment in a document's review thread. */
public record FeedbackResponse(
        Long id,
        Long documentId,
        Long projectId,
        UserSummaryDto advisor,
        String comment,
        LocalDateTime createdAt) {
}
