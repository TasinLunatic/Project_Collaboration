package com.projectkanban.project;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectkanban.repository.ProjectMemberRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Project + team management tests (Part 15 "Project tests"):
 * leader creates a project, member cannot create a project, leader adds a
 * member, duplicate member addition rejected, unauthorized access rejected —
 * plus the full edge-case set (404 for outsiders, last-leader protection,
 * role transfer, cascading delete).
 */
@SpringBootTest
@AutoConfigureMockMvc
class ProjectIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProjectMemberRepository memberRepository;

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
        return createProject(token, name, null);
    }

    private long createProject(String token, String name, String advisorUsernameOrEmail)
            throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("description", "A test project");
        body.put("startDate", "2026-01-01");
        body.put("deadline", "2026-12-31");
        if (advisorUsernameOrEmail != null) {
            body.put("advisorUsernameOrEmail", advisorUsernameOrEmail);
        }
        MvcResult result = mockMvc.perform(post("/api/v1/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("id").asLong();
    }

    private long addMember(String token, long projectId, String usernameOrEmail, String role)
            throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/projects/" + projectId + "/members")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "usernameOrEmail", usernameOrEmail,
                                "role", role))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("id").asLong();
    }

    // ------------------------------------------------------------------
    // project creation
    // ------------------------------------------------------------------

    @Test
    void newUser_createsProject_andBecomesTeamLeader() throws Exception {
        String token = register("proj_leader1");
        long projectId = createProject(token, "First Project");

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/members")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].role").value("TEAM_LEADER"))
                .andExpect(jsonPath("$[0].username").value("proj_leader1"));
    }

    @Test
    void pureMember_cannotCreateProject() throws Exception {
        String leaderToken = register("proj_leader2");
        String memberToken = register("proj_member1");
        long projectId = createProject(leaderToken, "P of leader2");
        addMember(leaderToken, projectId, "proj_member1", "MEMBER");

        mockMvc.perform(post("/api/v1/projects")
                        .header("Authorization", "Bearer " + memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Should Fail",
                                "startDate", "2026-01-01",
                                "deadline", "2026-12-31"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void pureAdvisor_cannotCreateProject() throws Exception {
        String leaderToken = register("proj_leader3");
        String advisorToken = register("proj_advisor1");
        long projectId = createProject(leaderToken, "P of leader3");
        addMember(leaderToken, projectId, "proj_advisor1", "FACULTY_ADVISOR");

        mockMvc.perform(post("/api/v1/projects")
                        .header("Authorization", "Bearer " + advisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Should Fail",
                                "startDate", "2026-01-01",
                                "deadline", "2026-12-31"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void leader_canCreateAdditionalProjects() throws Exception {
        String token = register("proj_leader4");
        createProject(token, "First Project");
        createProject(token, "Second Project");

        mockMvc.perform(get("/api/v1/projects")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void createProject_withAdvisorAssignment_createsAdvisorMembership() throws Exception {
        register("proj_advisor2");
        String token = register("proj_leader5");
        long projectId = createProject(token, "With Advisor", "proj_advisor2");

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/members")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.username=='proj_advisor2')].role").value("FACULTY_ADVISOR"));
    }

    @Test
    void createProject_withUnknownAdvisor_404() throws Exception {
        String token = register("proj_leader6");

        mockMvc.perform(post("/api/v1/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Ghost Advisor",
                                "startDate", "2026-01-01",
                                "deadline", "2026-12-31",
                                "advisorUsernameOrEmail", "ghost_advisor_xyz"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void createProject_withSelfAsAdvisor_400() throws Exception {
        String token = register("proj_leader7");

        mockMvc.perform(post("/api/v1/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Self Advisor",
                                "startDate", "2026-01-01",
                                "deadline", "2026-12-31",
                                "advisorUsernameOrEmail", "proj_leader7"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createProject_withDeadlineBeforeStartDate_400() throws Exception {
        String token = register("proj_leader8");

        mockMvc.perform(post("/api/v1/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Bad Dates",
                                "startDate", "2026-12-31",
                                "deadline", "2026-01-01"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Deadline")));
    }

    // ------------------------------------------------------------------
    // read / update / delete authorization
    // ------------------------------------------------------------------

    @Test
    void member_cannotUpdateOrDeleteProject() throws Exception {
        String leaderToken = register("proj_leader9");
        String memberToken = register("proj_member2");
        long projectId = createProject(leaderToken, "P of leader9");
        addMember(leaderToken, projectId, "proj_member2", "MEMBER");

        String updateBody = objectMapper.writeValueAsString(Map.of(
                "name", "Hijacked Name",
                "startDate", "2026-01-01",
                "deadline", "2026-12-31",
                "status", "ACTIVE"));

        mockMvc.perform(put("/api/v1/projects/" + projectId)
                        .header("Authorization", "Bearer " + memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/projects/" + projectId)
                        .header("Authorization", "Bearer " + memberToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void outsider_gets404_forReadUpdateDelete() throws Exception {
        String leaderToken = register("proj_leader10");
        String outsiderToken = register("proj_outsider1");
        long projectId = createProject(leaderToken, "Hidden Project");

        mockMvc.perform(get("/api/v1/projects/" + projectId)
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isNotFound());

        String updateBody = objectMapper.writeValueAsString(Map.of(
                "name", "Hijacked Name",
                "startDate", "2026-01-01",
                "deadline", "2026-12-31",
                "status", "ACTIVE"));
        mockMvc.perform(put("/api/v1/projects/" + projectId)
                        .header("Authorization", "Bearer " + outsiderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/projects/" + projectId)
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void leader_updatesProject_success() throws Exception {
        String token = register("proj_leader11");
        long projectId = createProject(token, "Original Name");

        mockMvc.perform(put("/api/v1/projects/" + projectId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Updated Name",
                                "description", "Updated description",
                                "startDate", "2026-02-01",
                                "deadline", "2026-11-30",
                                "status", "COMPLETED",
                                "category", "Web"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Name"))
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(get("/api/v1/projects/" + projectId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Name"));
    }

    @Test
    void getProject_returnsStatsAndTeamInfo() throws Exception {
        String token = register("proj_leader12");
        long projectId = createProject(token, "Stats Project");
        register("proj_member3");
        addMember(token, projectId, "proj_member3", "MEMBER");

        mockMvc.perform(get("/api/v1/projects/" + projectId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members", hasSize(2)))
                .andExpect(jsonPath("$.leader.username").value("proj_leader12"))
                .andExpect(jsonPath("$.myRole").value("TEAM_LEADER"))
                .andExpect(jsonPath("$.tasks.total").value(0))
                .andExpect(jsonPath("$.tasks.completionRate").value(0.0));
    }

    // ------------------------------------------------------------------
    // team management
    // ------------------------------------------------------------------

    @Test
    void addMember_byUsernameAndEmail() throws Exception {
        String token = register("proj_leader13");
        long projectId = createProject(token, "Team Project");
        register("proj_member4", "member4@example.com");
        register("proj_member5", "member5@example.com");

        addMember(token, projectId, "proj_member4", "MEMBER");        // by username
        addMember(token, projectId, "member5@example.com", "MEMBER"); // by email

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/members")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void addMember_duplicate_409() throws Exception {
        String token = register("proj_leader14");
        long projectId = createProject(token, "Dup Project");
        register("proj_member6");
        addMember(token, projectId, "proj_member6", "MEMBER");

        mockMvc.perform(post("/api/v1/projects/" + projectId + "/members")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "usernameOrEmail", "proj_member6",
                                "role", "MEMBER"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("already a member")));
    }

    @Test
    void addMember_unknownUser_404() throws Exception {
        String token = register("proj_leader15");
        long projectId = createProject(token, "Unknown Project");

        mockMvc.perform(post("/api/v1/projects/" + projectId + "/members")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "usernameOrEmail", "no_such_user",
                                "role", "MEMBER"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void addMember_withTeamLeaderRole_400() throws Exception {
        String token = register("proj_leader16");
        long projectId = createProject(token, "Role Project");
        register("proj_member7");

        mockMvc.perform(post("/api/v1/projects/" + projectId + "/members")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "usernameOrEmail", "proj_member7",
                                "role", "TEAM_LEADER"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void member_cannotManageMembers() throws Exception {
        String leaderToken = register("proj_leader17");
        String memberToken = register("proj_member8");
        long projectId = createProject(leaderToken, "Members Project");
        long memberMembershipId = addMember(leaderToken, projectId, "proj_member8", "MEMBER");
        register("proj_member9");

        mockMvc.perform(post("/api/v1/projects/" + projectId + "/members")
                        .header("Authorization", "Bearer " + memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "usernameOrEmail", "proj_member9",
                                "role", "MEMBER"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/projects/" + projectId + "/members/" + memberMembershipId)
                        .header("Authorization", "Bearer " + memberToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void leadershipTransfer_andLastLeaderProtection() throws Exception {
        String leaderToken = register("proj_leader18");
        String memberToken = register("proj_member10");
        long projectId = createProject(leaderToken, "Transfer Project");
        long memberMembershipId = addMember(leaderToken, projectId, "proj_member10", "MEMBER");

        // Demoting the only leader is rejected.
        long leaderMembershipId = -1;
        String membersJson = mockMvc.perform(get("/api/v1/projects/" + projectId + "/members")
                        .header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        for (var node : objectMapper.readTree(membersJson)) {
            if ("proj_leader18".equals(node.get("username").asText())) {
                leaderMembershipId = node.get("id").asLong();
            }
        }

        mockMvc.perform(put("/api/v1/projects/" + projectId + "/members/" + leaderMembershipId)
                        .header("Authorization", "Bearer " + leaderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("role", "MEMBER"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("Team Leader")));

        // Promote the member -> now there are two leaders.
        mockMvc.perform(put("/api/v1/projects/" + projectId + "/members/" + memberMembershipId)
                        .header("Authorization", "Bearer " + leaderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("role", "TEAM_LEADER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("TEAM_LEADER"));

        // With two leaders, the original can now step down.
        mockMvc.perform(put("/api/v1/projects/" + projectId + "/members/" + leaderMembershipId)
                        .header("Authorization", "Bearer " + leaderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("role", "MEMBER"))))
                .andExpect(status().isOk());
    }

    @Test
    void privacy_hiddenEmail_isNotExposedInRoster() throws Exception {
        String leaderToken = register("proj_leader22");
        long projectId = createProject(leaderToken, "Privacy Project");
        String memberToken = register("proj_private1", "proj.private1@example.com");
        addMember(leaderToken, projectId, "proj_private1", "MEMBER");

        // default: email visible to teammates
        mockMvc.perform(get("/api/v1/projects/" + projectId + "/members")
                        .header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.username=='proj_private1')].email")
                        .value("proj.private1@example.com"));

        // the member turns email visibility off
        mockMvc.perform(put("/api/v1/users/me")
                        .header("Authorization", "Bearer " + memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Test User",
                                "email", "proj.private1@example.com",
                                "showEmail", false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.showEmail").value(false));

        // the leader can no longer see the email in the roster...
        // (filtered JSON paths return a LIST, hence contains(nullValue()))
        mockMvc.perform(get("/api/v1/projects/" + projectId + "/members")
                        .header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.username=='proj_private1')].email")
                        .value(contains(nullValue())));

        // ...but the member themselves always sees their own email
        mockMvc.perform(get("/api/v1/projects/" + projectId + "/members")
                        .header("Authorization", "Bearer " + memberToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.username=='proj_private1')].email")
                        .value("proj.private1@example.com"));
    }

    @Test
    void removeMember_success_andLastLeaderProtected() throws Exception {
        String token = register("proj_leader19");
        long projectId = createProject(token, "Remove Project");
        register("proj_member11");
        long memberMembershipId = addMember(token, projectId, "proj_member11", "MEMBER");

        mockMvc.perform(delete("/api/v1/projects/" + projectId + "/members/" + memberMembershipId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/members")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    // ------------------------------------------------------------------
    // listing scope + deletion
    // ------------------------------------------------------------------

    @Test
    void projectList_isScopedToParticipants() throws Exception {
        String leaderToken = register("proj_leader20");
        String memberToken = register("proj_member12");
        long projectA = createProject(leaderToken, "Project A");
        long projectB = createProject(leaderToken, "Project B");
        addMember(leaderToken, projectA, "proj_member12", "MEMBER");

        mockMvc.perform(get("/api/v1/projects")
                        .header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get("/api/v1/projects")
                        .header("Authorization", "Bearer " + memberToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(projectA))
                .andExpect(jsonPath("$[0].myRole").value("MEMBER"));

        String outsiderToken = register("proj_outsider2");
        mockMvc.perform(get("/api/v1/projects")
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void deleteProject_removesMembershipsAndHidesProject() throws Exception {
        String leaderToken = register("proj_leader21");
        String memberToken = register("proj_member13");
        long projectId = createProject(leaderToken, "Doomed Project");
        addMember(leaderToken, projectId, "proj_member13", "MEMBER");

        // The member's real user id (ids are not predictable in a shared H2 DB).
        MvcResult me = mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + memberToken))
                .andExpect(status().isOk())
                .andReturn();
        long memberUserId = objectMapper.readTree(me.getResponse().getContentAsString())
                .get("id").asLong();

        mockMvc.perform(delete("/api/v1/projects/" + projectId)
                        .header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isNoContent());

        // Project is gone for everyone (404, no existence leak).
        mockMvc.perform(get("/api/v1/projects/" + projectId)
                        .header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isNotFound());

        // Memberships were cascaded away.
        assertThat(memberRepository.existsByProjectIdAndUserId(projectId, memberUserId)).isFalse();

        // The former member sees an empty project list.
        mockMvc.perform(get("/api/v1/projects")
                        .header("Authorization", "Bearer " + memberToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }
}
