package com.notiflow.notifications.adapters;

import com.jayway.jsonpath.JsonPath;
import com.notiflow.support.IntegrationTest;
import com.notiflow.support.TestApi;
import com.notiflow.support.TestBusiness;
import com.notiflow.support.TestBusinesses;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class WidgetIntegrationTest {

    static final String INBOX = "/api/v1/widget/inbox";
    static final String ORIGIN = "https://shop.example";

    @Autowired
    MockMvc mvc;
    @Autowired
    TestApi api;
    @Autowired
    TestBusinesses businesses;

    TestBusiness business;

    @BeforeEach
    void registerBusiness() throws Exception {
        business = registerWithOrigin(ORIGIN);
        api.sendOne(business, "IN_APP", "user-1");
    }

    @Test
    void readsOnlyTheInboxOfItsRecipient() throws Exception {
        String token = token(business, "user-1");
        String messageId = JsonPath.read(widget(get(INBOX), token, ORIGIN)
                .andExpect(status().isOk())
                .andExpect(header().exists(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN))
                .andExpect(jsonPath("$.length()").value(1))
                .andReturn().getResponse().getContentAsString(), "$[0].id");

        String otherRecipient = token(business, "user-2");
        widget(get(INBOX), otherRecipient, ORIGIN).andExpect(jsonPath("$.length()").value(0));
        widget(post(INBOX + "/" + messageId + "/read"), otherRecipient, ORIGIN).andExpect(status().isNotFound());

        String otherBusiness = token(registerWithOrigin(ORIGIN), "user-1");
        widget(get(INBOX), otherBusiness, ORIGIN).andExpect(jsonPath("$.length()").value(0));
        widget(post(INBOX + "/" + messageId + "/read"), otherBusiness, ORIGIN).andExpect(status().isNotFound());

        widget(post(INBOX + "/" + messageId + "/read"), token, ORIGIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readAt").isNotEmpty());
    }

    @Test
    void worksOnlyFromAllowedOrigins() throws Exception {
        String token = token(business, "user-1");

        widget(get(INBOX), token, "https://evil.example")
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(get(INBOX).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void needsAValidToken() throws Exception {
        mvc.perform(get(INBOX).header(HttpHeaders.ORIGIN, ORIGIN)).andExpect(status().isUnauthorized());
        widget(get(INBOX), "wrong", ORIGIN)
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(get(INBOX).header(HttpHeaders.ORIGIN, ORIGIN).header("X-API-Key", business.apiKey()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void aWidgetTokenOpensNothingElse() throws Exception {
        widget(get("/api/v1/business"), token(business, "user-1"), ORIGIN).andExpect(status().isUnauthorized());
    }

    @Test
    void answersPreflightRequests() throws Exception {
        mvc.perform(options(INBOX).header(HttpHeaders.ORIGIN, ORIGIN)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "*"));
    }

    @Test
    void tokensNeedARecipientAndAnApiKey() throws Exception {
        api.create(business, "/api/v1/widget-tokens", "{\"recipient\": \" \"}").andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/widget-tokens")).andExpect(status().isUnauthorized());
    }

    private TestBusiness registerWithOrigin(String origin) throws Exception {
        TestBusiness registered = businesses.register();
        api.enable(registered, "IN_APP", null);
        mvc.perform(put("/api/v1/business").header("X-API-Key", registered.apiKey())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"companyName": "Acme", "messagePrefix": "", "messageSuffix": "", "allowedOrigins": ["%s"]}
                        """.formatted(origin))).andExpect(status().isOk());
        return registered;
    }

    private String token(TestBusiness owner, String recipient) throws Exception {
        String response = api.create(owner, "/api/v1/widget-tokens", "{\"recipient\": \"%s\"}".formatted(recipient))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.expiresAt").exists())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.token");
    }

    private ResultActions widget(MockHttpServletRequestBuilder request, String token, String origin) throws Exception {
        return mvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .header(HttpHeaders.ORIGIN, origin));
    }
}
