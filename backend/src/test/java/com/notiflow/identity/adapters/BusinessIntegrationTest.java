package com.notiflow.identity.adapters;

import com.jayway.jsonpath.JsonPath;
import com.notiflow.support.IntegrationTest;
import com.notiflow.support.TestBusiness;
import com.notiflow.support.TestBusinesses;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class BusinessIntegrationTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    TestBusinesses businesses;

    @Test
    void eachKeyOpensOnlyItsOwnBusiness() throws Exception {
        TestBusiness first = businesses.register();
        TestBusiness second = businesses.register();

        mvc.perform(get("/api/v1/business").header("X-API-Key", first.apiKey()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(first.id().toString()))
                .andExpect(jsonPath("$.apiKeyPrefix").value(first.apiKey().substring(0, 11)))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.apiKeyHash").doesNotExist());
        mvc.perform(get("/api/v1/business").header("X-API-Key", second.apiKey()))
                .andExpect(jsonPath("$.id").value(second.id().toString()));
    }

    @Test
    void rejectsAMissingOrUnknownKey() throws Exception {
        mvc.perform(get("/api/v1/business"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(get("/api/v1/business").header("X-API-Key", "nf_unknown"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void rotationInvalidatesTheOldKeyAtOnce() throws Exception {
        TestBusiness business = businesses.register();

        String response = mvc.perform(post("/api/v1/business/api-key/rotate").header("X-API-Key", business.apiKey()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String newKey = JsonPath.read(response, "$.apiKey");
        mvc.perform(get("/api/v1/business").header("X-API-Key", business.apiKey()))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/business").header("X-API-Key", newKey))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(business.id().toString()));
    }

    @Test
    void updatesOnlyItsOwnProfile() throws Exception {
        TestBusiness business = businesses.register();
        TestBusiness other = businesses.register();

        update(business, "https://shop.example:8443").andExpect(status().isOk());

        mvc.perform(get("/api/v1/business").header("X-API-Key", business.apiKey()))
                .andExpect(jsonPath("$.companyName").value("Renamed"))
                .andExpect(jsonPath("$.messagePrefix").value("<"))
                .andExpect(jsonPath("$.messageSuffix").value(">"))
                .andExpect(jsonPath("$.allowedOrigins[0]").value("https://shop.example:8443"));
        mvc.perform(get("/api/v1/business").header("X-API-Key", other.apiKey()))
                .andExpect(jsonPath("$.companyName").value("Acme"));
    }

    @Test
    void rejectsAnOriginWithAPath() throws Exception {
        update(businesses.register(), "https://shop.example/path").andExpect(status().isBadRequest());
    }

    private ResultActions update(TestBusiness business, String origin) throws Exception {
        return mvc.perform(put("/api/v1/business").header("X-API-Key", business.apiKey())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"companyName": "Renamed", "messagePrefix": "<", "messageSuffix": ">",
                         "allowedOrigins": ["%s"]}
                        """.formatted(origin)));
    }

    @Test
    void healthIsPublic() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health/readiness")).andExpect(status().isOk());
    }

    @Test
    void infoIsPublicAndShowsTheCommit() throws Exception {
        mvc.perform(get("/actuator/info")).andExpect(status().isOk())
                .andExpect(jsonPath("$.commit").value("unknown"));
    }
}
