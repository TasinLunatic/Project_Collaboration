package com.projectkanban.dto.feedback;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Advisor feedback comment (only advisors of the document's project may post). */
public record FeedbackCreateRequest(
        @NotBlank(message = "Comment is required")
        @Size(max = 2000, message = "Comment must be at most 2000 characters")
        String comment) {
}
