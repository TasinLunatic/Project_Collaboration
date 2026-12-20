package com.projectkanban.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

/**
 * A faculty advisor's review comment on a document. Only advisors who are
 * assigned (FACULTY_ADVISOR membership) to the document's project may write
 * feedback; the redundant project_id column makes that authorization check a
 * single indexed lookup.
 */
@Entity
@Table(name = "document_feedback")
@Getter
@Setter
@NoArgsConstructor
public class DocumentFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Deleting a document removes its feedback (matches schema.sql cascade).
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "document_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_feedback_document"))
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Document document;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "advisor_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_feedback_advisor"))
    private User advisor;

    // Deleting a project removes its feedback rows (matches schema.sql cascade).
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_feedback_project"))
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Project project;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String comment;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
