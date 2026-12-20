package com.projectkanban.mapper;

import com.projectkanban.dto.feedback.FeedbackResponse;
import com.projectkanban.entity.DocumentFeedback;

/** Feedback entity -> API DTO. */
public final class FeedbackMapper {

    private FeedbackMapper() {
    }

    public static FeedbackResponse toResponse(DocumentFeedback feedback) {
        return new FeedbackResponse(
                feedback.getId(),
                feedback.getDocument().getId(),
                feedback.getProject().getId(),
                UserMapper.toSummary(feedback.getAdvisor()),
                feedback.getComment(),
                feedback.getCreatedAt());
    }
}
