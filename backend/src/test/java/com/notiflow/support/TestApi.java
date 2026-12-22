package com.notiflow.support;

import com.jayway.jsonpath.JsonPath;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Calls the API with the key of a business. */
@TestComponent
public class TestApi {

    private final MockMvc mvc;

    TestApi(MockMvc mvc) {
        this.mvc = mvc;
    }

    public ResultActions read(TestBusiness business, String path, Object... variables) throws Exception {
        return mvc.perform(get(path, variables).header("X-API-Key", business.apiKey()));
    }

    public ResultActions create(TestBusiness business, String path, String body) throws Exception {
        return mvc.perform(post(path).header("X-API-Key", business.apiKey())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    public void enable(TestBusiness business, String channel, String credential) throws Exception {
        String json = credential == null ? "null" : "\"" + credential + "\"";
        mvc.perform(put("/api/v1/channels/" + channel).header("X-API-Key", business.apiKey())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\": true, \"credential\": %s}".formatted(json)))
                .andExpect(status().isOk());
    }

    public ResultActions send(TestBusiness business, String idempotencyKey, String body) throws Exception {
        return mvc.perform(post("/api/v1/notifications").header("X-API-Key", business.apiKey())
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    /** Sends to one channel and returns the id of the notification. */
    public UUID sendOne(TestBusiness business, String channel, String recipient) throws Exception {
        String json = recipient == null ? "null" : "\"" + recipient + "\"";
        String response = send(business, UUID.randomUUID().toString(), """
                {"channels": [{"channel": "%s", "recipient": %s}], "message": {"subject": "Hello", "body": "Hi"}}
                """.formatted(channel, json))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        return UUID.fromString(JsonPath.read(response, "$.notifications[0].id"));
    }
}
