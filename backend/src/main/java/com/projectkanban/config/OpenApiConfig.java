package com.projectkanban.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger UI is available at http://localhost:8080/swagger-ui.html
 * (authorize with a JWT via the "Authorize" button).
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI projectKanbanOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Project Collaboration & Progress Kanban System API")
                        .description("REST API for projects, teams, Kanban tasks, "
                                + "document archiving, advisor feedback and progress statistics.")
                        .version("1.0.0")
                        .contact(new Contact().name("Tasin Rahman")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .name("bearerAuth")
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
