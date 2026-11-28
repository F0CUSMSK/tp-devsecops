package com.example.democyber.security;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityIntegrationTest {

    private static final String TEST_USERNAME = "ci-test-user";
    private static final String TEST_SECRET = UUID.randomUUID().toString();

    @DynamicPropertySource
    static void registerSecurityProperties(DynamicPropertyRegistry registry) {
        registry.add("app.security.username", () -> TEST_USERNAME);
        registry.add("app.security.password", () -> TEST_SECRET);
    }

    @Autowired
    private MockMvc mockMvc;

    @Test
    void rootEndpointIsPublicAndSetsSecurityHeaders() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.application", is("democyber")))
                .andExpect(jsonPath("$.status", is("UP")))
                .andExpect(header().string("Content-Security-Policy", containsString("default-src 'self'")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Referrer-Policy", "no-referrer"))
                .andExpect(header().string("Permissions-Policy", containsString("geolocation=()")))
                .andExpect(header().string("Cross-Origin-Resource-Policy", "same-origin"));
    }

    @Test
    void actuatorHealthIsPublic() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("UP")));
    }

    @Test
    void apiTasksRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void apiTasksRejectsInvalidCredentials() throws Exception {
        mockMvc.perform(get("/api/tasks").with(httpBasic(TEST_USERNAME, "wrong-value")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void apiTasksAllowsValidHttpBasicCredentials() throws Exception {
        mockMvc.perform(get("/api/tasks").with(httpBasic(TEST_USERNAME, TEST_SECRET)))
                .andExpect(status().isOk());
    }

    @Test
    void actuatorPrometheusRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void actuatorPrometheusAllowsValidHttpBasicCredentials() throws Exception {
        mockMvc.perform(get("/actuator/prometheus").with(httpBasic(TEST_USERNAME, TEST_SECRET)))
                .andExpect(status().isOk());
    }
}
