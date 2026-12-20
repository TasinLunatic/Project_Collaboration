package com.projectkanban.repository;

import com.projectkanban.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    List<Document> findByProjectIdOrderByUploadedAtDesc(Long projectId);

    List<Document> findByProjectIdAndCategoryOrderByUploadedAtDesc(Long projectId,
                                                                   com.projectkanban.entity.DocumentCategory category);

    List<Document> findByProjectId(Long projectId);
}
