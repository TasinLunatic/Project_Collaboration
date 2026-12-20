package com.projectkanban;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the Project Collaboration &amp; Progress Kanban System API.
 *
 * <p>Layers: controller (HTTP) -> service (business rules + authorization)
 * -> repository (data access) -> MySQL 8 / local filesystem.</p>
 */
@SpringBootApplication
public class ProjectKanbanApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProjectKanbanApplication.class, args);
    }
}
