package com.abdel.jobtracker;

import com.abdel.jobtracker.security.JwtService;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthIntegrationTest extends IntegrationTest {

    @Test
    void registerNormalizesEmailAndHashesPassword() throws Exception {
        register("Ada@Example.com");

        assertThat(userRepository.findByEmail("ada@example.com"))
                .hasValueSatisfying(user -> assertThat(user.getPassword()).startsWith("$2").isNotEqualTo(PASSWORD));
    }

    @Test
    void registerRejectsEmailThatDiffersOnlyByCase() throws Exception {
        register("ada@example.com");

        mockMvc.perform(json(post("/api/v1/auth/register"),
                        Map.of("name", "Ada", "email", "ADA@example.com", "password", PASSWORD)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Email is already registered"));
    }

    @Test
    void registerReportsEveryInvalidField() throws Exception {
        mockMvc.perform(json(post("/api/v1/auth/register"),
                        Map.of("name", " ", "email", "not-an-email", "password", "short")))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.name").isNotEmpty())
                .andExpect(jsonPath("$.errors.email").isNotEmpty())
                .andExpect(jsonPath("$.errors.password").isNotEmpty());
    }

    @Test
    void registerRejectsPasswordThatExceedsBcryptLimitInBytes() throws Exception {
        mockMvc.perform(json(post("/api/v1/auth/register"),
                        Map.of("name", "Ada", "email", "ada@example.com", "password", "é".repeat(37))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginReturnsUsableToken() throws Exception {
        register("ada@example.com");

        String body = mockMvc.perform(json(post("/api/v1/auth/login"),
                        Map.of("email", "Ada@example.com", "password", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(body).get("accessToken").asText();

        mockMvc.perform(get("/api/v1/applications").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void loginGivesTheSameAnswerForWrongPasswordAndUnknownEmail() throws Exception {
        register("ada@example.com");

        for (String email : new String[] {"ada@example.com", "nobody@example.com"}) {
            mockMvc.perform(json(post("/api/v1/auth/login"), Map.of("email", email, "password", "wrong-password")))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.detail").value("Invalid email or password"));
        }
    }

    @Test
    void protectedEndpointRequiresToken() throws Exception {
        mockMvc.perform(get("/api/v1/applications"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void protectedEndpointRejectsTokenSignedWithAnotherSecret() throws Exception {
        assertRejected(new JwtService("x".repeat(32), Duration.ofHours(1)).generateToken(1L));
    }

    @Test
    void protectedEndpointRejectsExpiredToken() throws Exception {
        Instant now = Instant.now();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer("job-application-tracker")
                .subject("1")
                .issueTime(Date.from(now.minus(Duration.ofHours(2))))
                .expirationTime(Date.from(now.minus(Duration.ofHours(1))))
                .build();
        SignedJWT token = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        token.sign(new MACSigner(JWT_SECRET));

        assertRejected(token.serialize());
    }

    private void assertRejected(String token) throws Exception {
        mockMvc.perform(get("/api/v1/applications").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }
}
