package com.projectkanban.repository;

import com.projectkanban.entity.DocumentFeedback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DocumentFeedbackRepository extends JpaRepository<DocumentFeedback, Long> {

    /** Feedback history of a document, oldest first (like a review thread). */
    List<DocumentFeedback> findByDocumentIdOrderByCreatedAtAsc(Long documentId);
}
