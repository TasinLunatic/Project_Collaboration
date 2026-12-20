package com.projectkanban.task;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectkanban.entity.Task;
import com.projectkanban.entity.TaskStatus;
import com.projectkanban.repository.TaskRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Task & Kanban tests (Part 15 "Task tests" + "Overdue tests"):
 * leader creates/assigns tasks, member moves own tasks only, advisor is
 * read-only, status persists in the database, and the four overdue cases.
 */
@SpringBootTest
@AutoConfigureMockMvc
class TaskIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TaskRepository taskRepository;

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
                            LocalDate startDate, LocalDate dueDate, String priority)
            throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("title", title);
        body.put("startDate", startDate.toString());
        body.put("dueDate", dueDate.toString());
        if (assigneeId != null) {
            body.put("assigneeId", assigneeId);
        }
        if (priority != null) {
            body.put("priority", priority);
        }
        MvcResult result = mockMvc.perform(post("/api/v1/projects/" + projectId + "/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    // ------------------------------------------------------------------
    // creation & assignment
    // ------------------------------------------------------------------

    @Test
    void leader_createsTask_withDefaults() throws Exception {
        String token = register("task_leader1");
        long projectId = createProject(token, "P1");
        long memberUserId = userIdOf(token);

        long taskId = createTask(token, projectId, "Default Task", memberUserId,
                LocalDate.now().minusDays(2), LocalDate.now().plusDays(5), null);

        mockMvc.perform(get("/api/v1/tasks/" + taskId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.priority").value("MEDIUM"))
                .andExpect(jsonPath("$.assignedTo.id").value(memberUserId));
    }

    @Test
    void leader_createsUnassignedTask() throws Exception {
        String token = register("task_leader2");
        long projectId = createProject(token, "P2");

        long taskId = createTask(token, projectId, "Unassigned Task", null,
                LocalDate.now(), LocalDate.now().plusDays(3), "LOW");

        mockMvc.perform(get("/api/v1/tasks/" + taskId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignedTo").value(nullValue()));
    }

    @Test
    void createTask_assigneeOutsideProject_rejected() throws Exception {
        String leaderToken = register("task_leader3");
        long projectId = createProject(leaderToken, "P3");
        String outsiderToken = register("task_outsider1");
        long outsiderId = userIdOf(outsiderToken);

        mockMvc.perform(post("/api/v1/projects/" + projectId + "/tasks")
                        .header("Authorization", "Bearer " + leaderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Bad Assignee",
                                "assigneeId", outsiderId,
                                "startDate", LocalDate.now().toString(),
                                "dueDate", LocalDate.now().plusDays(3).toString()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("members of this project")));
    }

    @Test
    void createTask_assignAdvisor_rejected() throws Exception {
        String leaderToken = register("task_leader4");
        long projectId = createProject(leaderToken, "P4");
        String advisorToken = register("task_advisor1");
        long advisorId = userIdOf(advisorToken);
        addMember(leaderToken, projectId, "task_advisor1", "FACULTY_ADVISOR");

        mockMvc.perform(post("/api/v1/projects/" + projectId + "/tasks")
                        .header("Authorization", "Bearer " + leaderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Advisor Task",
                                "assigneeId", advisorId,
                                "startDate", LocalDate.now().toString(),
                                "dueDate", LocalDate.now().plusDays(3).toString()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Faculty Advisor")));
    }

    @Test
    void member_cannotCreateTask() throws Exception {
        String leaderToken = register("task_leader5");
        long projectId = createProject(leaderToken, "P5");
        String memberToken = register("task_member1");
        addMember(leaderToken, projectId, "task_member1", "MEMBER");

        mockMvc.perform(post("/api/v1/projects/" + projectId + "/tasks")
                        .header("Authorization", "Bearer " + memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Forbidden Task",
                                "startDate", LocalDate.now().toString(),
                                "dueDate", LocalDate.now().plusDays(3).toString()))))
                .andExpect(status().isForbidden());
    }

    @Test
    void createTask_blankTitle_rejected() throws Exception {
        String token = register("task_leader6");
        long projectId = createProject(token, "P6");

        mockMvc.perform(post("/api/v1/projects/" + projectId + "/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "   ",
                                "startDate", LocalDate.now().toString(),
                                "dueDate", LocalDate.now().plusDays(3).toString()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists());
    }

    @Test
    void createTask_dueBeforeStart_rejected() throws Exception {
        String token = register("task_leader7");
        long projectId = createProject(token, "P7");

        mockMvc.perform(post("/api/v1/projects/" + projectId + "/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Bad Dates",
                                "startDate", LocalDate.now().plusDays(5).toString(),
                                "dueDate", LocalDate.now().toString()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Due date")));
    }

    @Test
    void createTask_missingProject_404() throws Exception {
        String token = register("task_leader8");

        mockMvc.perform(post("/api/v1/projects/999999/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Ghost Project Task",
                                "startDate", LocalDate.now().toString(),
                                "dueDate", LocalDate.now().plusDays(3).toString()))))
                .andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------------
    // status workflow (Part 15 task tests)
    // ------------------------------------------------------------------

    @Test
    void member_updatesOwnTaskStatus_andItPersistsInDatabase() throws Exception {
        String leaderToken = register("task_leader9");
        long projectId = createProject(leaderToken, "P9");
        String memberToken = register("task_member2");
        long memberUserId = userIdOf(memberToken);
        addMember(leaderToken, projectId, "task_member2", "MEMBER");

        long taskId = createTask(leaderToken, projectId, "My Task", memberUserId,
                LocalDate.now().minusDays(1), LocalDate.now().plusDays(5), null);

        mockMvc.perform(patch("/api/v1/tasks/" + taskId + "/status")
                        .header("Authorization", "Bearer " + memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "IN_PROGRESS"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        // Persisted in the database, not just in the response.
        Task saved = taskRepository.findById(taskId).orElseThrow();
        assertThat(saved.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);

        // A fresh GET sees the new status too.
        mockMvc.perform(get("/api/v1/tasks/" + taskId)
                        .header("Authorization", "Bearer " + memberToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void member_cannotUpdateAnotherMembersTaskStatus() throws Exception {
        String leaderToken = register("task_leader10");
        long projectId = createProject(leaderToken, "P10");
        String memberAToken = register("task_member3");
        String memberBToken = register("task_member4");
        long memberBUserId = userIdOf(memberBToken);
        addMember(leaderToken, projectId, "task_member3", "MEMBER");
        addMember(leaderToken, projectId, "task_member4", "MEMBER");

        long taskId = createTask(leaderToken, projectId, "B's Task", memberBUserId,
                LocalDate.now(), LocalDate.now().plusDays(4), null);

        mockMvc.perform(patch("/api/v1/tasks/" + taskId + "/status")
                        .header("Authorization", "Bearer " + memberAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "COMPLETED"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void member_cannotEditOrDeleteTasks() throws Exception {
        String leaderToken = register("task_leader11");
        long projectId = createProject(leaderToken, "P11");
        String memberToken = register("task_member5");
        long memberUserId = userIdOf(memberToken);
        addMember(leaderToken, projectId, "task_member5", "MEMBER");

        long taskId = createTask(leaderToken, projectId, "Protected Task", memberUserId,
                LocalDate.now(), LocalDate.now().plusDays(4), null);

        mockMvc.perform(put("/api/v1/tasks/" + taskId)
                        .header("Authorization", "Bearer " + memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Hijacked",
                                "startDate", LocalDate.now().toString(),
                                "dueDate", LocalDate.now().plusDays(4).toString(),
                                "priority", "HIGH"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/tasks/" + taskId)
                        .header("Authorization", "Bearer " + memberToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void advisor_cannotModifyTasks() throws Exception {
        String leaderToken = register("task_leader12");
        long projectId = createProject(leaderToken, "P12");
        String advisorToken = register("task_advisor2");
        long advisorId = userIdOf(advisorToken);
        addMember(leaderToken, projectId, "task_advisor2", "FACULTY_ADVISOR");
        long leaderUserId = userIdOf(leaderToken);

        long taskId = createTask(leaderToken, projectId, "Advised Task", leaderUserId,
                LocalDate.now(), LocalDate.now().plusDays(4), null);

        mockMvc.perform(patch("/api/v1/tasks/" + taskId + "/status")
                        .header("Authorization", "Bearer " + advisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "IN_PROGRESS"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/tasks/" + taskId)
                        .header("Authorization", "Bearer " + advisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Advisor Edit",
                                "startDate", LocalDate.now().toString(),
                                "dueDate", LocalDate.now().plusDays(4).toString(),
                                "priority", "HIGH"))))
                .andExpect(status().isForbidden());

        // ...but the advisor CAN read the task.
        mockMvc.perform(get("/api/v1/tasks/" + taskId)
                        .header("Authorization", "Bearer " + advisorToken))
                .andExpect(status().isOk());
    }

    @Test
    void leader_changesAnyTaskStatus() throws Exception {
        String leaderToken = register("task_leader13");
        long projectId = createProject(leaderToken, "P13");
        String memberToken = register("task_member6");
        long memberUserId = userIdOf(memberToken);
        addMember(leaderToken, projectId, "task_member6", "MEMBER");

        long taskId = createTask(leaderToken, projectId, "Leader Moves", memberUserId,
                LocalDate.now(), LocalDate.now().plusDays(4), null);

        mockMvc.perform(patch("/api/v1/tasks/" + taskId + "/status")
                        .header("Authorization", "Bearer " + leaderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "COMPLETED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void leader_editsAndDeletesTask() throws Exception {
        String leaderToken = register("task_leader14");
        long projectId = createProject(leaderToken, "P14");
        long leaderUserId = userIdOf(leaderToken);

        long taskId = createTask(leaderToken, projectId, "Original", leaderUserId,
                LocalDate.now(), LocalDate.now().plusDays(4), "LOW");

        mockMvc.perform(put("/api/v1/tasks/" + taskId)
                        .header("Authorization", "Bearer " + leaderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Renamed",
                                "description", "new description",
                                "assigneeId", leaderUserId,
                                "startDate", LocalDate.now().toString(),
                                "dueDate", LocalDate.now().plusDays(9).toString(),
                                "priority", "URGENT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Renamed"))
                .andExpect(jsonPath("$.priority").value("URGENT"));

        mockMvc.perform(delete("/api/v1/tasks/" + taskId)
                        .header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/tasks/" + taskId)
                        .header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void outsider_cannotSeeTask_404() throws Exception {
        String leaderToken = register("task_leader15");
        long projectId = createProject(leaderToken, "P15");
        long leaderUserId = userIdOf(leaderToken);
        long taskId = createTask(leaderToken, projectId, "Hidden Task", leaderUserId,
                LocalDate.now(), LocalDate.now().plusDays(4), null);
        String outsiderToken = register("task_outsider2");

        mockMvc.perform(get("/api/v1/tasks/" + taskId)
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------------
    // overdue detection — the four mandatory cases
    // ------------------------------------------------------------------

    @Test
    void overdue_incompletePastDueTask_isFlagged() throws Exception {
        String token = register("task_leader16");
        long projectId = createProject(token, "P16");
        long leaderUserId = userIdOf(token);

        long taskId = createTask(token, projectId, "Late Task", leaderUserId,
                LocalDate.now().minusDays(10), LocalDate.now().minusDays(2), null);

        mockMvc.perform(get("/api/v1/tasks/" + taskId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overdue").value(true))
                .andExpect(jsonPath("$.daysOverdue").value(2));
    }

    @Test
    void overdue_completedPastDueTask_isNotFlagged() throws Exception {
        String token = register("task_leader17");
        long projectId = createProject(token, "P17");
        long leaderUserId = userIdOf(token);

        long taskId = createTask(token, projectId, "Done Late", leaderUserId,
                LocalDate.now().minusDays(10), LocalDate.now().minusDays(2), null);

        mockMvc.perform(patch("/api/v1/tasks/" + taskId + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "COMPLETED"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/tasks/" + taskId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.overdue").value(false));
    }

    @Test
    void overdue_futureDueTask_isNotFlagged() throws Exception {
        String token = register("task_leader18");
        long projectId = createProject(token, "P18");
        long leaderUserId = userIdOf(token);

        long taskId = createTask(token, projectId, "Plenty of Time", leaderUserId,
                LocalDate.now(), LocalDate.now().plusDays(7), null);

        mockMvc.perform(get("/api/v1/tasks/" + taskId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overdue").value(false))
                .andExpect(jsonPath("$.daysOverdue").value(0));
    }

    @Test
    void overdue_extendingDueDate_removesTheFlag() throws Exception {
        String token = register("task_leader19");
        long projectId = createProject(token, "P19");
        long leaderUserId = userIdOf(token);

        long taskId = createTask(token, projectId, "Rescued Task", leaderUserId,
                LocalDate.now().minusDays(6), LocalDate.now().minusDays(1), null);

        mockMvc.perform(get("/api/v1/tasks/" + taskId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overdue").value(true));

        // Leader extends the due date into the future -> flag disappears.
        mockMvc.perform(put("/api/v1/tasks/" + taskId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Rescued Task",
                                "assigneeId", leaderUserId,
                                "startDate", LocalDate.now().minusDays(6).toString(),
                                "dueDate", LocalDate.now().plusDays(4).toString(),
                                "priority", "MEDIUM"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overdue").value(false));
    }

    // ------------------------------------------------------------------
    // filters & sorting
    // ------------------------------------------------------------------

    @Test
    void list_filtersAndSorting() throws Exception {
        String leaderToken = register("task_leader20");
        long projectId = createProject(leaderToken, "P20");
        String memberToken = register("task_member7");
        long memberUserId = userIdOf(memberToken);
        addMember(leaderToken, projectId, "task_member7", "MEMBER");
        long leaderUserId = userIdOf(leaderToken);

        long completed = createTask(leaderToken, projectId, "Alpha Feature", memberUserId,
                LocalDate.now().minusDays(9), LocalDate.now().plusDays(2), "HIGH");
        createTask(leaderToken, projectId, "Beta Overdue", memberUserId,
                LocalDate.now().minusDays(8), LocalDate.now().minusDays(3), "URGENT");
        createTask(leaderToken, projectId, "Gamma Docs", leaderUserId,
                LocalDate.now().minusDays(7), LocalDate.now().plusDays(6), "LOW");

        mockMvc.perform(patch("/api/v1/tasks/" + completed + "/status")
                        .header("Authorization", "Bearer " + memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "COMPLETED"))))
                .andExpect(status().isOk());

        // search by title
        mockMvc.perform(get("/api/v1/projects/" + projectId + "/tasks")
                        .param("search", "beta")
                        .header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Beta Overdue"));

        // filter by status
        mockMvc.perform(get("/api/v1/projects/" + projectId + "/tasks")
                        .param("status", "COMPLETED")
                        .header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // filter by priority
        mockMvc.perform(get("/api/v1/projects/" + projectId + "/tasks")
                        .param("priority", "URGENT")
                        .header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Beta Overdue"));

        // filter by assignee
        mockMvc.perform(get("/api/v1/projects/" + projectId + "/tasks")
                        .param("assigneeId", String.valueOf(leaderUserId))
                        .header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Gamma Docs"));

        // overdue-only
        mockMvc.perform(get("/api/v1/projects/" + projectId + "/tasks")
                        .param("overdueOnly", "true")
                        .header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].overdue").value(true));

        // sort by due date ascending -> Beta (-3) first, then Alpha (+2), Gamma (+6)
        mockMvc.perform(get("/api/v1/projects/" + projectId + "/tasks")
                        .param("sort", "due_date").param("dir", "asc")
                        .header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Beta Overdue"))
                .andExpect(jsonPath("$[2].title").value("Gamma Docs"));

        // sort by due date descending
        mockMvc.perform(get("/api/v1/projects/" + projectId + "/tasks")
                        .param("sort", "due_date").param("dir", "desc")
                        .header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Gamma Docs"));

        // invalid sort field rejected
        mockMvc.perform(get("/api/v1/projects/" + projectId + "/tasks")
                        .param("sort", "title; DROP TABLE tasks")
                        .header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void list_outsider_gets404() throws Exception {
        String leaderToken = register("task_leader21");
        long projectId = createProject(leaderToken, "P21");
        String outsiderToken = register("task_outsider3");

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/tasks")
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isNotFound());
    }
}
