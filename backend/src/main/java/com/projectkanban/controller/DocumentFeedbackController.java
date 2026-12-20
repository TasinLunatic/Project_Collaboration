package com.projectkanban.controller;

import com.projectkanban.dto.feedback.FeedbackCreateRequest;
import com.projectkanban.dto.feedback.FeedbackResponse;
import com.projectkanban.service.DocumentFeedbackService;
import com.projectkanban.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/documents/{documentId}/feedback")
@Tag(name = "Document Feedback", description = "Faculty advisor review comments on documents")
public class DocumentFeedbackController {

    private final DocumentFeedbackService feedbackService;

    public DocumentFeedbackController(DocumentFeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Post advisor feedback (Faculty Advisor of this project only)")
    public FeedbackResponse add(@PathVariable Long documentId,
                                @Valid @RequestBody FeedbackCreateRequest request) {
        return feedbackService.add(documentId, SecurityUtils.currentUserId(), request);
    }

    @GetMapping
    @Operation(summary = "Feedback history (project participants only)")
    public List<FeedbackResponse> list(@PathVariable Long documentId) {
        return feedbackService.list(documentId, SecurityUtils.currentUserId());
    }
}
