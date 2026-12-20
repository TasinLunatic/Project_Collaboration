package com.projectkanban.service;

import com.projectkanban.dto.feedback.FeedbackCreateRequest;
import com.projectkanban.dto.feedback.FeedbackResponse;
import com.projectkanban.entity.Document;
import com.projectkanban.entity.DocumentFeedback;
import com.projectkanban.entity.ProjectMember;
import com.projectkanban.exception.NotFoundException;
import com.projectkanban.mapper.FeedbackMapper;
import com.projectkanban.repository.DocumentFeedbackRepository;
import com.projectkanban.repository.DocumentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Advisor document review: only the FACULTY_ADVISOR of the document's project
 * may post feedback; every project participant may read the thread.
 */
@Service
public class DocumentFeedbackService {

    private final DocumentFeedbackRepository feedbackRepository;
    private final DocumentRepository documentRepository;
    private final PermissionService permissionService;

    public DocumentFeedbackService(DocumentFeedbackRepository feedbackRepository,
                                   DocumentRepository documentRepository,
                                   PermissionService permissionService) {
        this.feedbackRepository = feedbackRepository;
        this.documentRepository = documentRepository;
        this.permissionService = permissionService;
    }

    @Transactional
    public FeedbackResponse add(Long documentId, Long userId, FeedbackCreateRequest request) {
        Document document = requireDocument(documentId);
        // 404 for outsiders, 403 for participants who are not the advisor.
        ProjectMember advisor = permissionService.requireAdvisor(
                document.getProject().getId(), userId);

        DocumentFeedback feedback = new DocumentFeedback();
        feedback.setDocument(document);
        feedback.setAdvisor(advisor.getUser());
        feedback.setProject(document.getProject());
        feedback.setComment(request.comment().trim());
        feedbackRepository.save(feedback);

        return FeedbackMapper.toResponse(feedback);
    }

    @Transactional(readOnly = true)
    public List<FeedbackResponse> list(Long documentId, Long userId) {
        Document document = requireDocument(documentId);
        permissionService.requireParticipant(document.getProject().getId(), userId);

        return feedbackRepository.findByDocumentIdOrderByCreatedAtAsc(documentId)
                .stream().map(FeedbackMapper::toResponse).toList();
    }

    private Document requireDocument(Long documentId) {
        return documentRepository.findById(documentId)
                .orElseThrow(() -> new NotFoundException("Document not found"));
    }
}
