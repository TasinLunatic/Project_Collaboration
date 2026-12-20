package com.projectkanban.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * A team's project. Team membership (including the Team Leader role) is
 * modelled in {@link ProjectMember}, not here.
 */
@Entity
@Table(name = "projects")
@Check(name = "chk_projects_dates", constraints = "deadline >= start_date")
@Getter
@Setter
@NoArgsConstructor
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate deadline;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20,
            columnDefinition = "ENUM('ACTIVE','COMPLETED','ARCHIVED')")
    private ProjectStatus status = ProjectStatus.ACTIVE;

    @Column(length = 80)
    private String category;

    /** The user who created the project (audit column; may differ from the current leader). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false,
            foreignKey = @ForeignKey(name = "fk_projects_created_by"))
    private User createdBy;

    /*
     * Deliberately NO reverse @OneToMany to project_members here: child rows
     * are deleted by the database ON DELETE CASCADE. Mapping the reverse
     * collection would make Hibernate try to null the FK column before the
     * delete, which violates NOT NULL and breaks project deletion.
     * Member queries go through ProjectMemberRepository instead.
     */

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
