package com.notiflow.identity.adapters;

import com.notiflow.support.DashboardClient;
import com.notiflow.support.IntegrationTest;
import com.notiflow.support.TestBusiness;
import com.notiflow.support.TestBusinesses;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class SessionIntegrationTest {

    static final String BUSINESS = "/api/v1/business";

    @Autowired
    MockMvc mvc;
    @Autowired
    TestBusinesses businesses;

    TestBusiness business;
    DashboardClient dashboard;

    @BeforeEach
    void openDashboard() {
        business = businesses.register();
        dashboard = new DashboardClient(mvc);
    }

    @Test
    void theSessionOpensOnlyItsOwnBusinessUntilLogout() throws Exception {
        businesses.register();
        login();

        dashboard.send(get(BUSINESS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(business.id().toString()));

        dashboard.sendWithCsrf(delete("/api/v1/session")).andExpect(status().isNoContent());
        dashboard.send(get(BUSINESS)).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsWrongCredentials() throws Exception {
        dashboard.login(business.email(), "wrong")
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
        dashboard.login("unknown@acme.com", TestBusiness.PASSWORD).andExpect(status().isUnauthorized());
        dashboard.login(business.email(), "a".repeat(100)).andExpect(status().isUnauthorized());
        dashboard.send(get(BUSINESS)).andExpect(status().isUnauthorized());
    }

    @Test
    void changesNeedACsrfToken() throws Exception {
        mvc.perform(post("/api/v1/session").param("email", business.email()).param("password", TestBusiness.PASSWORD))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

        login();
        dashboard.send(get(BUSINESS));
        dashboard.send(post(BUSINESS + "/api-key/rotate")).andExpect(status().isForbidden());
        dashboard.sendWithCsrf(post(BUSINESS + "/api-key/rotate")).andExpect(status().isOk());
    }

    @Test
    void aWrongApiKeyIsRejectedEvenWithASession() throws Exception {
        login();

        dashboard.send(post(BUSINESS + "/api-key/rotate").header("X-API-Key", "wrong"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void apiKeysCreateNoSession() throws Exception {
        mvc.perform(get(BUSINESS).header("X-API-Key", business.apiKey()))
                .andExpect(status().isOk())
                .andExpect(request().sessionAttributeDoesNotExist("SPRING_SECURITY_CONTEXT"));
    }

    @Test
    void thereIsNoLoginPage() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isUnauthorized());
    }

    private void login() throws Exception {
        dashboard.login(business.email(), TestBusiness.PASSWORD).andExpect(status().isNoContent());
        dashboard.send(get(BUSINESS));
    }
}
