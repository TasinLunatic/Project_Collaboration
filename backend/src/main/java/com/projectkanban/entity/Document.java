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
 * Metadata of an archived project file. The bytes live on the local
 * filesystem under a SERVER-GENERATED name ({@link #storedFilename}, a UUID) —
 * the client-supplied filename is kept only for display/download purposes and
 * is never used as a filesystem path.
 */
@Entity
@Table(name = "documents", uniqueConstraints = {
        @UniqueConstraint(name = "uk_documents_stored_filename", columnNames = "stored_filename")
})
@Getter
@Setter
@NoArgsConstructor
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Deleting a project removes its document rows (matches schema.sql cascade).
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_documents_project"))
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "uploaded_by", nullable = false,
            foreignKey = @ForeignKey(name = "fk_documents_uploaded_by"))
    private User uploadedBy;

    /** The filename the user saw when uploading (e.g. "report.pdf"). */
    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    /** Server-generated unique storage name (UUID + sanitized extension). */
    @Column(name = "stored_filename", nullable = false, length = 255)
    private String storedFilename;

    /** Relative path inside the storage root, e.g. "1/550e8400-....pdf". */
    @Column(name = "storage_path", nullable = false, length = 500)
    private String storagePath;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30,
            columnDefinition = "ENUM('REQUIREMENT_SPECIFICATION','DESIGN_DOCUMENT','TEST_REPORT','PROJECT_REPORT','PRESENTATION','OTHER')")
    private DocumentCategory category = DocumentCategory.OTHER;

    @Column(name = "file_extension", nullable = false, length = 20)
    private String fileExtension;

    @Column(name = "file_size", nullable = false)
    private Long fileSize;

    @Column(length = 1000)
    private String description;

    @CreationTimestamp
    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private LocalDateTime uploadedAt;
}
