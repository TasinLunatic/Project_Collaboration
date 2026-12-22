package com.projectkanban.avatar;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import java.util.Base64;
import java.util.Comparator;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Profile picture tests (Change Request 4):
 * upload (valid/invalid/oversized), replace, delete, and the privacy rule —
 * only the user or project-mates may fetch the avatar (404 otherwise).
 * Test avatar limit is 2048 bytes (src/test/resources/application.yml).
 */
@SpringBootTest
@AutoConfigureMockMvc
class AvatarIntegrationTest {

    /** 1x1 transparent PNG (67 bytes) — well under the 2 KB test limit. */
    private static final byte[] PNG_BYTES = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private FileStorageService fileStorageService;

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
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Test User",
                                "username", username,
                                "email", username + "@example.com",
                                "password", "Passw0rd!",
                                "confirmPassword", "Passw0rd!"))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("token").asText();
    }

    private long userIdOf(String token) throws Exception {
        MvcResult me = mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(me.getResponse().getContentAsString()).get("id").asLong();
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

    private JsonNode uploadAvatar(String token, String filename, byte[] content) throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", filename, "image/png", content);
        MvcResult result = mockMvc.perform(multipart("/api/v1/users/me/avatar")
                        .file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    // ------------------------------------------------------------------
    // tests
    // ------------------------------------------------------------------

    @Test
    void uploadAvatar_storesFileAndServesToProjectMatesOnly() throws Exception {
        String leaderToken = register("av_leader1");
        long leaderId = userIdOf(leaderToken);
        String mateToken = register("av_mate1");
        addMate(leaderToken, "av_mate1");
        String strangerToken = register("av_stranger1");

        JsonNode profile = uploadAvatar(leaderToken, "photo.png", PNG_BYTES);

        String path = profile.get("avatarPath").asText();
        assertThat(path).endsWith(".png");
        Path stored = fileStorageService.resolve(path);
        assertThat(Files.exists(stored)).isTrue();

        // the user themself can fetch it
        MvcResult self = mockMvc.perform(get("/api/v1/users/" + leaderId + "/avatar")
                        .header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("image/png")))
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andReturn();
        assertThat(self.getResponse().getContentAsByteArray()).isEqualTo(PNG_BYTES);

        // a project-mate can fetch it
        mockMvc.perform(get("/api/v1/users/" + leaderId + "/avatar")
                        .header("Authorization", "Bearer " + mateToken))
                .andExpect(status().isOk());

        // a stranger gets 404 (no existence leak)
        mockMvc.perform(get("/api/v1/users/" + leaderId + "/avatar")
                        .header("Authorization", "Bearer " + strangerToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void uploadAvatar_rejectsInvalidTypeAndOversize() throws Exception {
        String token = register("av_leader2");

        MockMultipartFile textFile = new MockMultipartFile(
                "file", "notes.txt", "text/plain", "hello".getBytes());
        mockMvc.perform(multipart("/api/v1/users/me/avatar")
                        .file(textFile)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("PNG, JPG or JPEG")));

        byte[] big = new byte[3000]; // > 2048-byte test limit
        MockMultipartFile bigFile = new MockMultipartFile(
                "file", "big.png", "image/png", big);
        mockMvc.perform(multipart("/api/v1/users/me/avatar")
                        .file(bigFile)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("maximum size")));
    }

    @Test
    void replaceAvatar_removesTheOldFile() throws Exception {
        String token = register("av_leader3");
        long userId = userIdOf(token);

        JsonNode first = uploadAvatar(token, "photo.png", PNG_BYTES);
        Path firstFile = fileStorageService.resolve(first.get("avatarPath").asText());
        assertThat(Files.exists(firstFile)).isTrue();

        // replace with a .jpg
        MockMultipartFile jpg = new MockMultipartFile(
                "file", "photo.jpg", "image/jpeg", PNG_BYTES);
        MvcResult result = mockMvc.perform(multipart("/api/v1/users/me/avatar")
                        .file(jpg)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode second = objectMapper.readTree(result.getResponse().getContentAsString());

        assertThat(second.get("avatarPath").asText()).endsWith(".jpg");
        assertThat(Files.exists(firstFile)).isFalse(); // old file cleaned up
        assertThat(Files.exists(fileStorageService.resolve(
                second.get("avatarPath").asText()))).isTrue();
    }

    @Test
    void deleteAvatar_removesFileAndMetadata() throws Exception {
        String token = register("av_leader4");
        long userId = userIdOf(token);

        JsonNode profile = uploadAvatar(token, "photo.png", PNG_BYTES);
        Path stored = fileStorageService.resolve(profile.get("avatarPath").asText());

        mockMvc.perform(delete("/api/v1/users/me/avatar")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avatarPath").value(org.hamcrest.Matchers.nullValue()));

        assertThat(Files.exists(stored)).isFalse();
        mockMvc.perform(get("/api/v1/users/" + userId + "/avatar")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    private void addMate(String leaderToken, String mateUsername) throws Exception {
        long projectId = createProject(leaderToken, "Avatar Project");
        mockMvc.perform(post("/api/v1/projects/" + projectId + "/members")
                        .header("Authorization", "Bearer " + leaderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "usernameOrEmail", mateUsername,
                                "role", "MEMBER"))))
                .andExpect(status().isCreated());
    }
}
