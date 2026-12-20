package com.projectkanban.document;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectkanban.entity.Document;
import com.projectkanban.repository.DocumentRepository;
import com.projectkanban.service.FileStorageService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Document & feedback tests (Part 15 "Document tests" + "Feedback tests"):
 * valid upload, invalid type/size rejection, authorized download,
 * unauthorized download rejection, advisor-only feedback, feedback visible
 * to participants — plus category filtering, delete rules and physical-file
 * cleanup on project deletion.
 *
 * Test upload limit is 2048 bytes (src/test/resources/application.yml).
 */
@SpringBootTest
@AutoConfigureMockMvc
class DocumentIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private DocumentRepository documentRepository;

    /**
     * The API response intentionally does NOT expose storagePath (internal
     * detail) — tests read it from the entity instead.
     */
    private Path storedPathOf(long documentId) {
        Document entity = documentRepository.findById(documentId).orElseThrow();
        return fileStorageService.resolve(entity.getStoragePath());
    }

    @AfterEach
    void cleanupUploads() throws Exception {
        try (Stream<Path> paths = Files.walk(fileStorageService.getStorageRoot())) {
            paths.sorted(Comparator.reverseOrder())
                    .filter(p -> !p.equals(fileStorageService.getStorageRoot()))
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (Exception ignored) {
                        }
                    });
        } catch (Exception ignored) {
        }
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------

    private String register(String username) throws Exception {
        return register(username, username + "@example.com");
    }

    private String register(String username, String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Test User",
                                "username", username,
                                "email", email,
                                "password", "Passw0rd!",
                                "confirmPassword", "Passw0rd!"))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("token").asText();
    }

    private long createProject(String token, String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", name,
                                "startDate", "2026-01-01",
                                "deadline", "2026-12-31"))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private void addMember(String token, long projectId, String usernameOrEmail, String role)
            throws Exception {
        mockMvc.perform(post("/api/v1/projects/" + projectId + "/members")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "usernameOrEmail", usernameOrEmail,
                                "role", role))))
                .andExpect(status().isCreated());
    }

    private JsonNode upload(String token, long projectId, String filename,
                            String content, String category) throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", filename, "text/plain", content.getBytes());
        MvcResult result = mockMvc.perform(multipart("/api/v1/projects/" + projectId + "/documents")
                        .file(file)
                        .param("category", category)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    // ------------------------------------------------------------------
    // uploads
    // ------------------------------------------------------------------

    @Test
    void upload_validFile_storesMetadataAndPhysicalFile() throws Exception {
        String token = register("doc_leader1");
        long projectId = createProject(token, "D1");

        JsonNode doc = upload(token, projectId, "requirements.md", "# Requirements", "REQUIREMENT_SPECIFICATION");

        assertThat(doc.get("originalFilename").asText()).isEqualTo("requirements.md");
        assertThat(doc.get("category").asText()).isEqualTo("REQUIREMENT_SPECIFICATION");
        assertThat(doc.get("fileExtension").asText()).isEqualTo("md");

        // Physical file exists on disk under the server-generated path.
        Path stored = storedPathOf(doc.get("id").asLong());
        assertThat(Files.exists(stored)).isTrue();
        // ...and its content is intact.
        assertThat(Files.readString(stored)).isEqualTo("# Requirements");
    }

    @Test
    void upload_invalidFileType_rejected() throws Exception {
        String token = register("doc_leader2");
        long projectId = createProject(token, "D2");

        MockMultipartFile file = new MockMultipartFile(
                "file", "malware.exe", "application/octet-stream", "MZ...".getBytes());
        mockMvc.perform(multipart("/api/v1/projects/" + projectId + "/documents")
                        .file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("not allowed")));
    }

    @Test
    void upload_fileTooLarge_rejected() throws Exception {
        String token = register("doc_leader3");
        long projectId = createProject(token, "D3");

        byte[] big = new byte[3000]; // > 2048-byte test limit
        MockMultipartFile file = new MockMultipartFile("file", "big.txt", "text/plain", big);
        mockMvc.perform(multipart("/api/v1/projects/" + projectId + "/documents")
                        .file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("maximum allowed size")));
    }

    @Test
    void upload_emptyFile_rejected() throws Exception {
        String token = register("doc_leader4");
        long projectId = createProject(token, "D4");

        MockMultipartFile file = new MockMultipartFile("file", "empty.txt", "text/plain", new byte[0]);
        mockMvc.perform(multipart("/api/v1/projects/" + projectId + "/documents")
                        .file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void upload_memberAllowed_advisorForbidden() throws Exception {
        String leaderToken = register("doc_leader5");
        long projectId = createProject(leaderToken, "D5");
        String memberToken = register("doc_member1");
        String advisorToken = register("doc_advisor1");
        addMember(leaderToken, projectId, "doc_member1", "MEMBER");
        addMember(leaderToken, projectId, "doc_advisor1", "FACULTY_ADVISOR");

        upload(memberToken, projectId, "member-file.txt", "member", "OTHER"); // 201

        MockMultipartFile file = new MockMultipartFile(
                "file", "advisor-file.txt", "text/plain", "nope".getBytes());
        mockMvc.perform(multipart("/api/v1/projects/" + projectId + "/documents")
                        .file(file)
                        .header("Authorization", "Bearer " + advisorToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void upload_missingProject_404() throws Exception {
        String token = register("doc_leader6");
        MockMultipartFile file = new MockMultipartFile(
                "file", "x.txt", "text/plain", "x".getBytes());
        mockMvc.perform(multipart("/api/v1/projects/999999/documents")
                        .file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------------
    // listing & download
    // ------------------------------------------------------------------

    @Test
    void list_filtersByCategory() throws Exception {
        String token = register("doc_leader7");
        long projectId = createProject(token, "D7");
        upload(token, projectId, "spec.md", "spec", "REQUIREMENT_SPECIFICATION");
        upload(token, projectId, "design.md", "design", "DESIGN_DOCUMENT");
        upload(token, projectId, "notes.txt", "notes", "OTHER");

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/documents")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/documents")
                        .param("category", "DESIGN_DOCUMENT")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].originalFilename").value("design.md"));
    }

    @Test
    void download_authorized_returnsExactContentWithFilename() throws Exception {
        String leaderToken = register("doc_leader8");
        long projectId = createProject(leaderToken, "D8");
        String memberToken = register("doc_member2");
        String advisorToken = register("doc_advisor2");
        addMember(leaderToken, projectId, "doc_member2", "MEMBER");
        addMember(leaderToken, projectId, "doc_advisor2", "FACULTY_ADVISOR");

        JsonNode doc = upload(leaderToken, projectId, "report.txt", "report-content", "PROJECT_REPORT");
        long documentId = doc.get("id").asLong();

        // leader, member and advisor can all download
        for (String token : new String[]{leaderToken, memberToken, advisorToken}) {
            MvcResult result = mockMvc.perform(get("/api/v1/documents/" + documentId + "/download")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Disposition", containsString("report.txt")))
                    .andReturn();
            assertThat(result.getResponse().getContentAsByteArray())
                    .isEqualTo("report-content".getBytes());
        }
    }

    @Test
    void download_outsider_rejected() throws Exception {
        String leaderToken = register("doc_leader9");
        long projectId = createProject(leaderToken, "D9");
        JsonNode doc = upload(leaderToken, projectId, "secret.txt", "secret", "OTHER");
        String outsiderToken = register("doc_outsider1");

        mockMvc.perform(get("/api/v1/documents/" + doc.get("id").asLong() + "/download")
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------------
    // deletion
    // ------------------------------------------------------------------

    @Test
    void delete_leaderOnly_andRemovesPhysicalFile() throws Exception {
        String leaderToken = register("doc_leader10");
        long projectId = createProject(leaderToken, "D10");
        String memberToken = register("doc_member3");
        addMember(leaderToken, projectId, "doc_member3", "MEMBER");

        JsonNode doc = upload(memberToken, projectId, "temp.md", "temp", "OTHER");
        long documentId = doc.get("id").asLong();
        Path stored = storedPathOf(documentId);

        // member cannot delete
        mockMvc.perform(delete("/api/v1/documents/" + documentId)
                        .header("Authorization", "Bearer " + memberToken))
                .andExpect(status().isForbidden());

        // leader deletes: row + physical file gone
        mockMvc.perform(delete("/api/v1/documents/" + documentId)
                        .header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isNoContent());
        assertThat(Files.exists(stored)).isFalse();

        mockMvc.perform(get("/api/v1/documents/" + documentId)
                        .header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void deletingProject_removesPhysicalDocumentFiles() throws Exception {
        String leaderToken = register("doc_leader11");
        long projectId = createProject(leaderToken, "D11");
        JsonNode doc = upload(leaderToken, projectId, "orphan.md", "content", "OTHER");
        Path stored = storedPathOf(doc.get("id").asLong());
        assertThat(Files.exists(stored)).isTrue();

        mockMvc.perform(delete("/api/v1/projects/" + projectId)
                        .header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isNoContent());

        assertThat(Files.exists(stored)).isFalse();
    }

    // ------------------------------------------------------------------
    // advisor feedback
    // ------------------------------------------------------------------

    @Test
    void feedback_advisorPosts_participantsRead_membersCannotPost() throws Exception {
        String leaderToken = register("doc_leader12");
        long projectId = createProject(leaderToken, "D12");
        String memberToken = register("doc_member4");
        String advisorToken = register("doc_advisor3");
        addMember(leaderToken, projectId, "doc_member4", "MEMBER");
        addMember(leaderToken, projectId, "doc_advisor3", "FACULTY_ADVISOR");

        JsonNode doc = upload(leaderToken, projectId, "draft.md", "draft", "DESIGN_DOCUMENT");
        long documentId = doc.get("id").asLong();

        // member cannot post advisor feedback
        mockMvc.perform(post("/api/v1/documents/" + documentId + "/feedback")
                        .header("Authorization", "Bearer " + memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("comment", "I am not an advisor"))))
                .andExpect(status().isForbidden());

        // leader cannot post either
        mockMvc.perform(post("/api/v1/documents/" + documentId + "/feedback")
                        .header("Authorization", "Bearer " + leaderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("comment", "self review"))))
                .andExpect(status().isForbidden());

        // advisor posts
        mockMvc.perform(post("/api/v1/documents/" + documentId + "/feedback")
                        .header("Authorization", "Bearer " + advisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "comment", "Good structure, add more test coverage."))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.comment").value("Good structure, add more test coverage."))
                .andExpect(jsonPath("$.advisor.username").value("doc_advisor3"));

        // member and leader can read the thread
        for (String token : new String[]{memberToken, leaderToken, advisorToken}) {
            mockMvc.perform(get("/api/v1/documents/" + documentId + "/feedback")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].advisor.fullName").value("Test User"));
        }

        // outsiders cannot read the thread
        String outsiderToken = register("doc_outsider2");
        mockMvc.perform(get("/api/v1/documents/" + documentId + "/feedback")
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void feedback_advisorOfAnotherProject_cannotReview() throws Exception {
        String leaderToken = register("doc_leader13");
        long projectA = createProject(leaderToken, "D13a");
        long projectB = createProject(leaderToken, "D13b");
        String advisorToken = register("doc_advisor4");
        // advisor is assigned to project A only
        addMember(leaderToken, projectA, "doc_advisor4", "FACULTY_ADVISOR");

        JsonNode docB = upload(leaderToken, projectB, "b.md", "b", "OTHER");

        mockMvc.perform(post("/api/v1/documents/" + docB.get("id").asLong() + "/feedback")
                        .header("Authorization", "Bearer " + advisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("comment", "cross-project review"))))
                .andExpect(status().isNotFound()); // not a participant of B -> hidden
    }
}
