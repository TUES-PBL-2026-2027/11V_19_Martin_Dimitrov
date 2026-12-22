package com.notiflow.identity.adapters;

import com.notiflow.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class RegistrationIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Test
    void registersABusiness() throws Exception {
        register("test-invite", UUID.randomUUID() + "@acme.com", "a long password")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.businessId").exists())
                .andExpect(jsonPath("$.apiKey", startsWith("nf_")));
    }

    @Test
    void rejectsADuplicateEmailInAnyCase() throws Exception {
        String email = UUID.randomUUID() + "@acme.com";
        register("test-invite", email, "a long password").andExpect(status().isCreated());

        register("test-invite", email.toUpperCase(), "a long password")
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("This email is already registered"));
    }

    @Test
    void rejectsAWrongInviteCode() throws Exception {
        register("wrong", UUID.randomUUID() + "@acme.com", "a long password")
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void reportsInvalidFieldsWithoutTheirValues() throws Exception {
        register("test-invite", "not-an-email", "short")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.loginEmail").exists())
                .andExpect(jsonPath("$.errors.password").exists())
                .andExpect(content().string(not(containsString("not-an-email"))));
    }

    private ResultActions register(String inviteCode, String email, String password) throws Exception {
        return mvc.perform(post("/api/v1/businesses").contentType(MediaType.APPLICATION_JSON).content("""
                {"inviteCode": "%s", "loginEmail": "%s", "password": "%s",
                 "companyName": "Acme", "messagePrefix": "[Acme] ", "messageSuffix": ""}
                """.formatted(inviteCode, email, password)));
    }
}
