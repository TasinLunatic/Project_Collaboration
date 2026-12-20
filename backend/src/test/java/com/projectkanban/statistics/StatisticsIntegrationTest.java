package com.projectkanban.statistics;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Analytics tests (Part 15 "Analytics tests"):
 * completion rate correct, status distribution correct, workload correct,
 * empty projects produce no errors — plus role-based scoping of the data.
 */
@SpringBootTest
@AutoConfigureMockMvc
class StatisticsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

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

    private long createTask(String token, long projectId, String title, Long assigneeId,
                            LocalDate startDate, LocalDate dueDate) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("title", title);
        body.put("startDate", startDate.toString());
        body.put("dueDate", dueDate.toString());
        if (assigneeId != null) {
            body.put("assigneeId", assigneeId);
        }
        MvcResult result = mockMvc.perform(post("/api/v1/projects/" + projectId + "/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private void setStatus(String token, long taskId, String status) throws Exception {
        mockMvc.perform(patch("/api/v1/tasks/" + taskId + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", status))))
                .andExpect(status().isOk());
    }

    // ------------------------------------------------------------------
    // tests
    // ------------------------------------------------------------------

    @Test
    void completionRate_isCorrect() throws Exception {
        String token = register("stats_leader1");
        long projectId = createProject(token, "S1");
        long leaderId = userIdOf(token);

        createTask(token, projectId, "T1", leaderId, LocalDate.now(), LocalDate.now().plusDays(3));
        createTask(token, projectId, "T2", leaderId, LocalDate.now(), LocalDate.now().plusDays(3));
        createTask(token, projectId, "T3", leaderId, LocalDate.now(), LocalDate.now().plusDays(3));
        long done = createTask(token, projectId, "T4", leaderId,
                LocalDate.now(), LocalDate.now().plusDays(3));
        setStatus(token, done, "COMPLETED");

        // 1 of 4 completed -> 25.0%
        mockMvc.perform(get("/api/v1/projects/" + projectId + "/statistics")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tasks.total").value(4))
                .andExpect(jsonPath("$.tasks.completed").value(1))
                .andExpect(jsonPath("$.tasks.completionRate").value(25.0));
    }

    @Test
    void taskStatusDistribution_isCorrect() throws Exception {
        String token = register("stats_leader2");
        long projectId = createProject(token, "S2");
        long leaderId = userIdOf(token);

        long t1 = createTask(token, projectId, "A", leaderId,
                LocalDate.now(), LocalDate.now().plusDays(3));
        long t2 = createTask(token, projectId, "B", leaderId,
                LocalDate.now(), LocalDate.now().plusDays(3));
        createTask(token, projectId, "C", leaderId, LocalDate.now(), LocalDate.now().plusDays(3));
        createTask(token, projectId, "D", leaderId, LocalDate.now(), LocalDate.now().plusDays(3));
        setStatus(token, t1, "IN_PROGRESS");
        setStatus(token, t2, "IN_PROGRESS");

        // 2 TODO, 2 IN_PROGRESS, 0 COMPLETED
        mockMvc.perform(get("/api/v1/projects/" + projectId + "/statistics/task-status")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.TODO").value(2))
                .andExpect(jsonPath("$.IN_PROGRESS").value(2))
                .andExpect(jsonPath("$.COMPLETED").value(0));

        // the full statistics endpoint exposes the same distribution
        mockMvc.perform(get("/api/v1/projects/" + projectId + "/statistics")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusDistribution.TODO").value(2));
    }

    @Test
    void memberWorkload_isCorrect() throws Exception {
        String leaderToken = register("stats_leader3");
        long projectId = createProject(leaderToken, "S3");
        String memberToken = register("stats_member1");
        long memberId = userIdOf(memberToken);
        addMember(leaderToken, projectId, "stats_member1", "MEMBER");
        long leaderId = userIdOf(leaderToken);

        long t1 = createTask(leaderToken, projectId, "Member Done", memberId,
                LocalDate.now().minusDays(5), LocalDate.now().plusDays(2));
        long t2 = createTask(leaderToken, projectId, "Member Overdue", memberId,
                LocalDate.now().minusDays(6), LocalDate.now().minusDays(1));
        createTask(leaderToken, projectId, "Leader Todo", leaderId,
                LocalDate.now(), LocalDate.now().plusDays(5));
        setStatus(leaderToken, t1, "COMPLETED");

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/statistics/member-workload")
                        .header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                // member: 2 tasks -> 1 completed, 1 todo & overdue
                .andExpect(jsonPath("$[?(@.userId==" + memberId + ")].total").value(2))
                .andExpect(jsonPath("$[?(@.userId==" + memberId + ")].completed").value(1))
                .andExpect(jsonPath("$[?(@.userId==" + memberId + ")].todo").value(1))
                .andExpect(jsonPath("$[?(@.userId==" + memberId + ")].overdue").value(1))
                // leader: 1 todo
                .andExpect(jsonPath("$[?(@.userId==" + leaderId + ")].total").value(1))
                .andExpect(jsonPath("$[?(@.userId==" + leaderId + ")].todo").value(1));
    }

    @Test
    void advisors_areExcludedFromWorkload() throws Exception {
        String leaderToken = register("stats_leader4");
        long projectId = createProject(leaderToken, "S4");
        String advisorToken = register("stats_advisor1");
        addMember(leaderToken, projectId, "stats_advisor1", "FACULTY_ADVISOR");

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/statistics/member-workload")
                        .header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1))); // only the leader
    }

    @Test
    void emptyProject_statisticsDoNotError() throws Exception {
        String token = register("stats_leader5");
        long projectId = createProject(token, "S5");
        long leaderId = userIdOf(token);

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/statistics")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tasks.total").value(0))
                .andExpect(jsonPath("$.tasks.completionRate").value(0.0))
                .andExpect(jsonPath("$.statusDistribution.TODO").value(0))
                .andExpect(jsonPath("$.statusDistribution.IN_PROGRESS").value(0))
                .andExpect(jsonPath("$.statusDistribution.COMPLETED").value(0))
                // the leader appears in the workload with zeros
                .andExpect(jsonPath("$.memberWorkload[?(@.userId==" + leaderId + ")].total").value(0));
    }

    @Test
    void statistics_areScopedToParticipants() throws Exception {
        String leaderToken = register("stats_leader6");
        long projectId = createProject(leaderToken, "S6");
        String advisorToken = register("stats_advisor2");
        addMember(leaderToken, projectId, "stats_advisor2", "FACULTY_ADVISOR");
        String outsiderToken = register("stats_outsider1");

        // advisor (participant) can view
        mockMvc.perform(get("/api/v1/projects/" + projectId + "/statistics")
                        .header("Authorization", "Bearer " + advisorToken))
                .andExpect(status().isOk());

        // outsider gets 404
        mockMvc.perform(get("/api/v1/projects/" + projectId + "/statistics")
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void dashboard_aggregatesOnlyAccessibleProjects() throws Exception {
        String leaderToken = register("stats_leader7");
        String memberToken = register("stats_member2");
        long projectA = createProject(leaderToken, "Dash A");
        long projectB = createProject(leaderToken, "Dash B");
        addMember(leaderToken, projectA, "stats_member2", "MEMBER");
        long leaderId = userIdOf(leaderToken);

        // Project A: 2 tasks, 1 completed
        long done = createTask(leaderToken, projectA, "A1", leaderId,
                LocalDate.now(), LocalDate.now().plusDays(3));
        createTask(leaderToken, projectA, "A2", leaderId,
                LocalDate.now(), LocalDate.now().plusDays(3));
        setStatus(leaderToken, done, "COMPLETED");
        // Project B: 3 tasks, none completed, one overdue
        createTask(leaderToken, projectB, "B1", leaderId,
                LocalDate.now(), LocalDate.now().plusDays(3));
        createTask(leaderToken, projectB, "B2", leaderId,
                LocalDate.now(), LocalDate.now().plusDays(3));
        createTask(leaderToken, projectB, "B3", leaderId,
                LocalDate.now().minusDays(5), LocalDate.now().minusDays(1));

        // Leader sees both projects: 5 tasks, 1 completed -> 20.0%, 1 overdue
        mockMvc.perform(get("/api/v1/dashboard/statistics")
                        .header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProjects").value(2))
                .andExpect(jsonPath("$.totalTasks").value(5))
                .andExpect(jsonPath("$.completedTasks").value(1))
                .andExpect(jsonPath("$.overdueTasks").value(1))
                .andExpect(jsonPath("$.completionRate").value(20.0))
                .andExpect(jsonPath("$.projects", hasSize(2)));

        // Member sees only project A: 2 tasks, 1 completed -> 50.0%
        mockMvc.perform(get("/api/v1/dashboard/statistics")
                        .header("Authorization", "Bearer " + memberToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProjects").value(1))
                .andExpect(jsonPath("$.totalTasks").value(2))
                .andExpect(jsonPath("$.completedTasks").value(1))
                .andExpect(jsonPath("$.completionRate").value(50.0));

        // A user with no projects sees zeros, not errors.
        String lonelyToken = register("stats_lonely1");
        mockMvc.perform(get("/api/v1/dashboard/statistics")
                        .header("Authorization", "Bearer " + lonelyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProjects").value(0))
                .andExpect(jsonPath("$.totalTasks").value(0))
                .andExpect(jsonPath("$.completionRate").value(0.0))
                .andExpect(jsonPath("$.projects", hasSize(0)));
    }
}
