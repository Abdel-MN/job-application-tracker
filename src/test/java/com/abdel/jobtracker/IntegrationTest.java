package com.abdel.jobtracker;

import com.abdel.jobtracker.repository.JobApplicationRepository;
import com.abdel.jobtracker.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Runs against a real PostgreSQL instance that is shared by all integration tests. */
@SpringBootTest(properties = "app.jwt.secret=" + IntegrationTest.JWT_SECRET)
@AutoConfigureMockMvc
abstract class IntegrationTest {

    static final String JWT_SECRET = "test-only-secret-that-is-long-enough-for-hs256";
    static final String PASSWORD = "correct-horse-battery";

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        POSTGRES.start();
    }

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    JobApplicationRepository jobApplicationRepository;

    @Autowired
    UserRepository userRepository;

    @BeforeEach
    void cleanDatabase() {
        jobApplicationRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
    }

    MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Object body) throws Exception {
        return request.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
    }

    /** Registers a user and returns the value of an Authorization header for them. */
    String register(String email) throws Exception {
        String body = mockMvc.perform(json(post("/api/v1/auth/register"),
                        Map.of("name", "Test User", "email", email, "password", PASSWORD)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + objectMapper.readTree(body).get("accessToken").asText();
    }
}
