package com.tasktracker.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tasktracker.dto.ProjectRequest;
import com.tasktracker.dto.TaskRequest;
import com.tasktracker.entity.TaskPriority;
import com.tasktracker.entity.TaskStatus;
import com.tasktracker.service.ProjectService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TaskControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProjectService projectService;

    private Long projectId;

    @BeforeEach
    void setUp() {
        ProjectRequest projectRequest = new ProjectRequest();
        projectRequest.setName("Test Project " + System.nanoTime());
        projectRequest.setDescription("Project for integration tests");
        projectId = projectService.create(projectRequest).getId();
    }

    @Test
    void createTask_thenReturns201WithBody() throws Exception {
        TaskRequest request = new TaskRequest();
        request.setTitle("Write README");
        request.setDescription("Document setup steps");
        request.setStatus(TaskStatus.TODO);
        request.setPriority(TaskPriority.HIGH);
        request.setDueDate(LocalDate.now().plusDays(3));
        request.setProjectId(projectId);

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.title", is("Write README")))
                .andExpect(jsonPath("$.status", is("TODO")))
                .andExpect(jsonPath("$.priority", is("HIGH")));
    }

    @Test
    void createTask_withBlankTitle_thenReturns400WithDetails() throws Exception {
        TaskRequest request = new TaskRequest();
        request.setTitle("");
        request.setProjectId(projectId);

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.details", hasItem(containsString("title"))));
    }

    @Test
    void createTask_withUnknownProject_thenReturns422() throws Exception {
        TaskRequest request = new TaskRequest();
        request.setTitle("Orphan task");
        request.setProjectId(999999L);

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void getTask_whenMissing_thenReturns404() throws Exception {
        mockMvc.perform(get("/api/tasks/{id}", 987654))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));
    }

    @Test
    void fullCrudLifecycle() throws Exception {
        TaskRequest createReq = new TaskRequest();
        createReq.setTitle("Initial title");
        createReq.setProjectId(projectId);
        createReq.setPriority(TaskPriority.LOW);

        String response = mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Long id = objectMapper.readTree(response).get("id").asLong();

        // Read
        mockMvc.perform(get("/api/tasks/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Initial title")));

        // Update
        TaskRequest updateReq = new TaskRequest();
        updateReq.setTitle("Updated title");
        updateReq.setProjectId(projectId);
        updateReq.setStatus(TaskStatus.DOING);
        updateReq.setPriority(TaskPriority.HIGH);

        mockMvc.perform(put("/api/tasks/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Updated title")))
                .andExpect(jsonPath("$.status", is("DOING")));

        // Mark complete via PATCH status
        mockMvc.perform(patch("/api/tasks/{id}/status", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"done\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("DONE")));

        // Delete
        mockMvc.perform(delete("/api/tasks/{id}", id))
                .andExpect(status().isNoContent());

        // Confirm gone
        mockMvc.perform(get("/api/tasks/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void listTasks_filterByStatusAndPaginate() throws Exception {
        for (int i = 0; i < 3; i++) {
            TaskRequest req = new TaskRequest();
            req.setTitle("Task " + i);
            req.setProjectId(projectId);
            req.setStatus(TaskStatus.TODO);
            req.setDueDate(LocalDate.now().plusDays(i));
            mockMvc.perform(post("/api/tasks")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isCreated());
        }

        mockMvc.perform(get("/api/tasks")
                        .param("status", "TODO")
                        .param("projectId", projectId.toString())
                        .param("page", "0")
                        .param("size", "2")
                        .param("sortBy", "dueDate")
                        .param("sortDir", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(3)))
                .andExpect(jsonPath("$.size", is(2)));
    }

    @Test
    void listTasks_withInvalidSortField_thenReturns422() throws Exception {
        mockMvc.perform(get("/api/tasks").param("sortBy", "notAField"))
                .andExpect(status().isUnprocessableEntity());
    }
}
