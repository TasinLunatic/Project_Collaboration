package com.projectkanban.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectkanban.entity.User;
import com.projectkanban.repository.UserRepository;
import com.projectkanban.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end HTTP tests for authentication and account management.
 * Runs on H2 (MySQL compatibility mode) — see src/test/resources/application.yml.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthService authService;

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------

    private String register(String username, String email) throws Exception {
        return register(username, email, "Passw0rd!");
    }

    private String register(String username, String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Test User",
                                "username", username,
                                "email", email,
                                "password", password,
                                "confirmPassword", password))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").exists())
                .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.get("token").asText();
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    // ------------------------------------------------------------------
    // registration
    // ------------------------------------------------------------------

    @Test
    void register_createsAccountWithBcryptHashAndReturnsToken() throws Exception {
        String token = register("reg_user1", "reg.user1@example.com");

        assertThat(token).isNotBlank();

        User saved = userRepository.findByUsernameOrEmailIgnoreCase("reg_user1").orElseThrow();
        assertThat(saved.getPasswordHash()).startsWith("$2");          // BCrypt format
        assertThat(saved.getPasswordHash()).isNotEqualTo("Passw0rd!"); // never plaintext
        assertThat(passwordEncoder.matches("Passw0rd!", saved.getPasswordHash())).isTrue();
    }

    @Test
    void register_responseNeverContainsPasswordData() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Test User",
                                "username", "reg_user2",
                                "email", "reg.user2@example.com",
                                "password", "Passw0rd!",
                                "confirmPassword", "Passw0rd!"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.user.password").doesNotExist())
                .andExpect(jsonPath("$.user.username").value("reg_user2"));
    }

    @Test
    void register_rejectsDuplicateUsername() throws Exception {
        register("dup_user1", "dup.user1@example.com");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Test User",
                                "username", "dup_user1",
                                "email", "another.email@example.com",
                                "password", "Passw0rd!",
                                "confirmPassword", "Passw0rd!"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("already taken")));
    }

    @Test
    void register_rejectsDuplicateEmail() throws Exception {
        register("dup_user2", "dup.user2@example.com");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Test User",
                                "username", "dup_user3",
                                "email", "dup.user2@example.com",
                                "password", "Passw0rd!",
                                "confirmPassword", "Passw0rd!"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("already registered")));
    }

    @Test
    void register_rejectsWeakPassword() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Test User",
                                "username", "weak_user1",
                                "email", "weak.user1@example.com",
                                "password", "short",
                                "confirmPassword", "short"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void register_rejectsMismatchedPasswords() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Test User",
                                "username", "mismatch_user1",
                                "email", "mismatch.user1@example.com",
                                "password", "Passw0rd!",
                                "confirmPassword", "Different1!"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("do not match")));
    }

    @Test
    void register_rejectsInvalidEmail() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Test User",
                                "username", "badmail_user1",
                                "email", "not-an-email",
                                "password", "Passw0rd!",
                                "confirmPassword", "Passw0rd!"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    // ------------------------------------------------------------------
    // login
    // ------------------------------------------------------------------

    @Test
    void login_succeedsWithUsername() throws Exception {
        register("login_user1", "login.user1@example.com");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", "login_user1", "password", "Passw0rd!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.user.username").value("login_user1"));
    }

    @Test
    void login_succeedsWithEmailIgnoringCase() throws Exception {
        register("login_user2", "login.user2@example.com");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "username", "LOGIN.USER2@EXAMPLE.COM",
                                "password", "Passw0rd!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.username").value("login_user2"));
    }

    @Test
    void login_rejectsWrongPassword() throws Exception {
        register("login_user3", "login.user3@example.com");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", "login_user3", "password", "WrongPass1"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid username or password"));
    }

    @Test
    void login_rejectsUnknownUser() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", "ghost_user", "password", "Passw0rd!"))))
                .andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------
    // protected endpoints / current user
    // ------------------------------------------------------------------

    @Test
    void protectedEndpoint_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void protectedEndpoint_withInvalidToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer definitely-not-a-valid-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void me_returnsCurrentUserProfile() throws Exception {
        String token = register("me_user1", "me.user1@example.com");

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("me_user1"))
                .andExpect(jsonPath("$.email").value("me.user1@example.com"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void logout_returnsOk() throws Exception {
        String token = register("logout_user1", "logout.user1@example.com");

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    // ------------------------------------------------------------------
    // profile management
    // ------------------------------------------------------------------

    @Test
    void updateProfile_updatesAndPersists() throws Exception {
        String token = register("prof_user1", "prof.user1@example.com");

        mockMvc.perform(put("/api/v1/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Updated Name",
                                "email", "prof.user1.updated@example.com"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Updated Name"))
                .andExpect(jsonPath("$.email").value("prof.user1.updated@example.com"));

        User saved = userRepository.findByUsernameOrEmailIgnoreCase("prof_user1").orElseThrow();
        assertThat(saved.getFullName()).isEqualTo("Updated Name");
    }

    @Test
    void updateProfile_rejectsEmailTakenByAnotherUser() throws Exception {
        register("prof_owner", "prof.owner@example.com");
        String token = register("prof_taker", "prof.taker@example.com");

        mockMvc.perform(put("/api/v1/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Test User",
                                "email", "prof.owner@example.com"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("already in use")));
    }

    @Test
    void updateProfile_savesExtendedFields_andNormalizesBlanks() throws Exception {
        String token = register("prof_extended", "prof.extended@example.com");

        mockMvc.perform(put("/api/v1/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Extended User",
                                "email", "prof.extended@example.com",
                                "phone", "+880 1712-345678",
                                "jobTitle", "Student / Frontend Developer",
                                "department", "Computer Science",
                                "location", "Dhaka, Bangladesh",
                                "bio", "Building collaborative tools for course projects.",
                                "githubUrl", "https://github.com/extended-user",
                                "linkedinUrl", "https://linkedin.com/in/extended-user",
                                "showEmail", false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobTitle").value("Student / Frontend Developer"))
                .andExpect(jsonPath("$.department").value("Computer Science"))
                .andExpect(jsonPath("$.githubUrl").value("https://github.com/extended-user"))
                .andExpect(jsonPath("$.showEmail").value(false));

        // persisted — a fresh GET returns the same data
        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").value("Building collaborative tools for course projects."))
                .andExpect(jsonPath("$.phone").value("+880 1712-345678"));

        // blank optional values normalize to null (not stored as empty strings)
        mockMvc.perform(put("/api/v1/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Extended User",
                                "email", "prof.extended@example.com",
                                "phone", "",
                                "jobTitle", "",
                                "department", "",
                                "location", "",
                                "bio", "   ",
                                "githubUrl", "",
                                "linkedinUrl", ""))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value(nullValue()))
                .andExpect(jsonPath("$.bio").value(nullValue()))
                // showEmail was omitted -> the privacy setting is preserved
                .andExpect(jsonPath("$.showEmail").value(false));
    }

    @Test
    void socialProviders_endpointIsPublic_andReportsNothingEnabledByDefault() throws Exception {
        mockMvc.perform(get("/api/v1/auth/social-providers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[?(@.id=='github')].enabled").value(false))
                .andExpect(jsonPath("$[?(@.id=='google')].enabled").value(false))
                .andExpect(jsonPath("$[?(@.id=='apple')].enabled").value(false))
                .andExpect(jsonPath("$[?(@.id=='apple')].note").exists());
    }

    @Test
    void oauthUser_isCreatedWithSynthesizedIdentity() throws Exception {
        register("oauth_helper1", "oauth.helper1@example.com");

        User created = authService.findOrCreateOAuthUser("google", Map.of(
                "sub", "123456789",
                "name", "OAuth Test User",
                "email", "oauth.newcomer@example.com"));

        assertThat(created.getUsername()).isEqualTo("google_123456789");
        assertThat(created.getEmail()).isEqualTo("oauth.newcomer@example.com");
        assertThat(created.getFullName()).isEqualTo("OAuth Test User");
        // password login is disabled: a random BCrypt hash nobody knows
        assertThat(created.getPasswordHash()).startsWith("$2");
        assertThat(passwordEncoder.matches("Passw0rd!", created.getPasswordHash())).isFalse();
    }

    @Test
    void oauthUser_withoutEmail_getsSynthesizedEmail() throws Exception {
        register("oauth_helper2", "oauth.helper2@example.com");

        User created = authService.findOrCreateOAuthUser("github", Map.of(
                "id", 42,
                "login", "gh-user"));

        assertThat(created.getUsername()).isEqualTo("github_42");
        assertThat(created.getEmail()).isEqualTo("github_42@oauth.local");
    }

    @Test
    void oauthUser_linksToExistingAccountByEmail() throws Exception {
        register("link_target", "link.target@example.com");
        User existing = userRepository.findByUsernameOrEmailIgnoreCase("link_target").orElseThrow();

        User linked = authService.findOrCreateOAuthUser("github", Map.of(
                "login", "someone-else",
                "id", 99,
                "email", "link.target@example.com"));

        assertThat(linked.getId()).isEqualTo(existing.getId());
        // no duplicate account was created
        assertThat(userRepository.existsByUsernameIgnoreCase("github_99")).isFalse();
    }

    @Test
    void oauthUser_usernameCollision_getsUniqueSuffix() throws Exception {
        register("google_42", "collision.42@example.com");

        User created = authService.findOrCreateOAuthUser("google", Map.of(
                "sub", "42",
                "name", "Collision User"));

        assertThat(created.getUsername()).isNotEqualTo("google_42");
        assertThat(created.getUsername()).startsWith("google_42");
        assertThat(userRepository.existsByUsernameIgnoreCase(created.getUsername())).isTrue();
    }

    @Test
    void updateProfile_rejectsInvalidUrlOrPhone() throws Exception {
        String token = register("prof_badurl", "prof.badurl@example.com");

        mockMvc.perform(put("/api/v1/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Test User",
                                "email", "prof.badurl@example.com",
                                "githubUrl", "not-a-url"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.githubUrl").exists());

        mockMvc.perform(put("/api/v1/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Test User",
                                "email", "prof.badurl@example.com",
                                "phone", "abc"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.phone").exists());
    }

    // ------------------------------------------------------------------
    // password change
    // ------------------------------------------------------------------

    @Test
    void changePassword_rejectsWrongCurrentPassword() throws Exception {
        String token = register("pwd_user1", "pwd.user1@example.com");

        mockMvc.perform(put("/api/v1/users/me/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "currentPassword", "WrongPass1",
                                "newPassword", "NewPassw0rd!",
                                "confirmPassword", "NewPassw0rd!"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("incorrect")));
    }

    @Test
    void changePassword_succeedsAndOldPasswordStopsWorking() throws Exception {
        String token = register("pwd_user2", "pwd.user2@example.com");

        mockMvc.perform(put("/api/v1/users/me/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "currentPassword", "Passw0rd!",
                                "newPassword", "NewPassw0rd!",
                                "confirmPassword", "NewPassw0rd!"))))
                .andExpect(status().isOk());

        // old password -> 401
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", "pwd_user2", "password", "Passw0rd!"))))
                .andExpect(status().isUnauthorized());

        // new password -> 200
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", "pwd_user2", "password", "NewPassw0rd!"))))
                .andExpect(status().isOk());
    }

    // ------------------------------------------------------------------
    // user search
    // ------------------------------------------------------------------

    @Test
    void userSearch_returnsMatchingUsers() throws Exception {
        register("sfind_alpha", "sfind.alpha@example.com");
        register("sfind_beta", "sfind.beta@example.com");
        String token = register("sfind_searcher", "sfind.searcher@example.com");

        mockMvc.perform(get("/api/v1/users/search")
                        .param("q", "sfind")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].email").doesNotExist());
    }

    @Test
    void userSearch_rejectsTooShortQuery() throws Exception {
        String token = register("sfind_short", "sfind.short@example.com");

        mockMvc.perform(get("/api/v1/users/search")
                        .param("q", "a")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }
}
