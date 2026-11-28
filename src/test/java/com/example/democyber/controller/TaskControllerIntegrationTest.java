package com.example.democyber.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.democyber.dto.TaskRequest;
import com.example.democyber.model.TaskStatus;
import com.example.democyber.repository.TaskRepository;
import java.util.UUID;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class TaskControllerIntegrationTest {

        private static final String TEST_USERNAME = "ci-task-user";
        private static final String TEST_SECRET = UUID.randomUUID().toString();

        @DynamicPropertySource
        static void registerSecurityProperties(DynamicPropertyRegistry registry) {
                registry.add("app.security.username", () -> TEST_USERNAME);
                registry.add("app.security.password", () -> TEST_SECRET);
        }

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @Autowired
        private TaskRepository taskRepository;

        @BeforeEach
        void cleanDatabase() {
                taskRepository.deleteAll();
        }

        @Test
        void fullCrudLifecycleWorksEndToEnd() throws Exception {
                TaskRequest createRequest = new TaskRequest(
                                "Implement Shift-Left Security",
                                "Add Gitleaks, SonarCloud, Trivy, and OWASP ZAP",
                                TaskStatus.TODO);

                MvcResult createResult = mockMvc.perform(post("/api/tasks")
                                .with(httpBasic(TEST_USERNAME, TEST_SECRET))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(createRequest)))
                                .andExpect(status().isCreated())
                                .andExpect(header().string("Location", containsString("/api/tasks/")))
                                .andExpect(jsonPath("$.id", notNullValue()))
                                .andExpect(jsonPath("$.title", is("Implement Shift-Left Security")))
                                .andExpect(jsonPath("$.status", is("TODO")))
                                .andReturn();

                Long createdId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                                .get("id")
                                .asLong();

                mockMvc.perform(get("/api/tasks")
                                .with(httpBasic(TEST_USERNAME, TEST_SECRET)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$", hasSize(1)))
                                .andExpect(jsonPath("$[0].id", is(createdId.intValue())));

                mockMvc.perform(get("/api/tasks/{id}", createdId)
                                .with(httpBasic(TEST_USERNAME, TEST_SECRET)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.title", is("Implement Shift-Left Security")));

                TaskRequest updateRequest = new TaskRequest(
                                "Shift-Left Security Complete",
                                "Verified in CI pipeline",
                                TaskStatus.DONE);

                mockMvc.perform(put("/api/tasks/{id}", createdId)
                                .with(httpBasic(TEST_USERNAME, TEST_SECRET))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(updateRequest)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.title", is("Shift-Left Security Complete")))
                                .andExpect(jsonPath("$.status", is("DONE")));

                mockMvc.perform(delete("/api/tasks/{id}", createdId)
                                .with(httpBasic(TEST_USERNAME, TEST_SECRET)))
                                .andExpect(status().isNoContent());

                mockMvc.perform(get("/api/tasks/{id}", createdId)
                                .with(httpBasic(TEST_USERNAME, TEST_SECRET)))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.status", is(404)))
                                .andExpect(jsonPath("$.error", is("Not Found")));
        }

        @Test
        void createTaskRejectsBlankTitleWithValidationError() throws Exception {
                TaskRequest invalidRequest = new TaskRequest("   ", "Description", TaskStatus.TODO);

                mockMvc.perform(post("/api/tasks")
                                .with(httpBasic(TEST_USERNAME, TEST_SECRET))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(invalidRequest)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.status", is(400)))
                                .andExpect(jsonPath("$.error", is("Validation Failed")))
                                .andExpect(jsonPath("$.fieldErrors.title", notNullValue()));
        }

        @Test
        void malformedJsonReturnsBadRequest() throws Exception {
                mockMvc.perform(post("/api/tasks")
                                .with(httpBasic(TEST_USERNAME, TEST_SECRET))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"title\": \"Bad\", \"status\": \"INVALID_ENUM\"}"))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.status", is(400)))
                                .andExpect(jsonPath("$.error", is("Bad Request")));
        }

        @Test
        void invalidPathVariableReturnsBadRequest() throws Exception {
                mockMvc.perform(get("/api/tasks/not-a-number")
                                .with(httpBasic(TEST_USERNAME, TEST_SECRET)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.status", is(400)));
        }
}
