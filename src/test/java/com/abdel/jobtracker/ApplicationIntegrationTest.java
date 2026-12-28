package com.abdel.jobtracker;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApplicationIntegrationTest extends IntegrationTest {

    private static final String BASE = "/api/v1/applications";

    private String ada;
    private String grace;

    @BeforeEach
    void createUsers() throws Exception {
        ada = register("ada@example.com");
        grace = register("grace@example.com");
    }

    @Test
    void createReturnsLocationOfReadableApplication() throws Exception {
        long id = create(ada, "Acme", "APPLIED", "2026-01-10");

        mockMvc.perform(get(BASE + "/" + id).header(HttpHeaders.AUTHORIZATION, ada))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.companyName").value("Acme"))
                .andExpect(jsonPath("$.status").value("APPLIED"))
                .andExpect(jsonPath("$.appliedDate").value("2026-01-10"));
    }

    @Test
    void createRejectsUnknownStatusAndMissingFields() throws Exception {
        mockMvc.perform(json(post(BASE), body("Acme", "GHOSTED", "2026-01-10"))
                        .header(HttpHeaders.AUTHORIZATION, ada))
                .andExpect(status().isBadRequest());

        mockMvc.perform(json(post(BASE), Map.of("notes", "only notes")).header(HttpHeaders.AUTHORIZATION, ada))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.companyName").isNotEmpty())
                .andExpect(jsonPath("$.errors.position").isNotEmpty())
                .andExpect(jsonPath("$.errors.status").isNotEmpty())
                .andExpect(jsonPath("$.errors.appliedDate").isNotEmpty());
    }

    @Test
    void updateIsPersisted() throws Exception {
        long id = create(ada, "Acme", "APPLIED", "2026-01-10");

        mockMvc.perform(json(put(BASE + "/" + id), body("Acme", "OFFER", "2026-01-10"))
                        .header(HttpHeaders.AUTHORIZATION, ada))
                .andExpect(status().isOk());

        mockMvc.perform(get(BASE + "/" + id).header(HttpHeaders.AUTHORIZATION, ada))
                .andExpect(jsonPath("$.status").value("OFFER"));
    }

    @Test
    void deleteRemovesApplication() throws Exception {
        long id = create(ada, "Acme", "APPLIED", "2026-01-10");

        mockMvc.perform(delete(BASE + "/" + id).header(HttpHeaders.AUTHORIZATION, ada))
                .andExpect(status().isNoContent());
        mockMvc.perform(get(BASE + "/" + id).header(HttpHeaders.AUTHORIZATION, ada))
                .andExpect(status().isNotFound());
    }

    @Test
    void applicationsOfOtherUsersCannotBeReadChangedOrDeleted() throws Exception {
        long id = create(ada, "Acme", "APPLIED", "2026-01-10");
        String uri = BASE + "/" + id;

        mockMvc.perform(get(uri).header(HttpHeaders.AUTHORIZATION, grace)).andExpect(status().isNotFound());
        mockMvc.perform(json(put(uri), body("Hijacked", "OFFER", "2026-01-10"))
                .header(HttpHeaders.AUTHORIZATION, grace)).andExpect(status().isNotFound());
        mockMvc.perform(delete(uri).header(HttpHeaders.AUTHORIZATION, grace)).andExpect(status().isNotFound());

        mockMvc.perform(get(uri).header(HttpHeaders.AUTHORIZATION, ada))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.companyName").value("Acme"));
    }

    @Test
    void listReturnsOwnApplicationsNewestFirst() throws Exception {
        create(ada, "Older", "APPLIED", "2026-01-10");
        create(ada, "Newer", "INTERVIEW", "2026-02-10");
        create(grace, "Hidden", "APPLIED", "2026-03-10");

        mockMvc.perform(get(BASE).header(HttpHeaders.AUTHORIZATION, ada))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].companyName", contains("Newer", "Older")))
                .andExpect(jsonPath("$.page.totalElements").value(2));
    }

    @Test
    void listFiltersByStatus() throws Exception {
        create(ada, "Acme", "APPLIED", "2026-01-10");
        create(ada, "Globex", "INTERVIEW", "2026-02-10");

        mockMvc.perform(get(BASE).param("status", "INTERVIEW").header(HttpHeaders.AUTHORIZATION, ada))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].companyName", contains("Globex")));
    }

    @Test
    void listRejectsInvalidStatusAndSortProperty() throws Exception {
        mockMvc.perform(get(BASE).param("status", "GHOSTED").header(HttpHeaders.AUTHORIZATION, ada))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get(BASE).param("sort", "salary").header(HttpHeaders.AUTHORIZATION, ada))
                .andExpect(status().isBadRequest());
    }

    @Test
    void statsCountOnlyOwnApplicationsAndIncludeEmptyStatuses() throws Exception {
        create(ada, "Acme", "APPLIED", "2026-01-10");
        create(ada, "Globex", "APPLIED", "2026-01-11");
        create(ada, "Initech", "REJECTED", "2026-01-12");
        create(grace, "Hidden", "OFFER", "2026-01-13");

        mockMvc.perform(get(BASE + "/stats").header(HttpHeaders.AUTHORIZATION, ada))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.byStatus.APPLIED").value(2))
                .andExpect(jsonPath("$.byStatus.INTERVIEW").value(0))
                .andExpect(jsonPath("$.byStatus.OFFER").value(0))
                .andExpect(jsonPath("$.byStatus.REJECTED").value(1));
    }

    private long create(String authorization, String company, String status, String appliedDate) throws Exception {
        var response = mockMvc.perform(json(post(BASE), body(company, status, appliedDate))
                        .header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isCreated())
                .andReturn().getResponse();
        long id = objectMapper.readTree(response.getContentAsString()).get("id").asLong();
        assertThat(response.getHeader(HttpHeaders.LOCATION)).endsWith(BASE + "/" + id);
        return id;
    }

    private static Map<String, Object> body(String company, String status, String appliedDate) {
        return Map.of("companyName", company, "position", "Junior Java Developer",
                "status", status, "appliedDate", appliedDate, "notes", "Applied through LinkedIn");
    }
}
