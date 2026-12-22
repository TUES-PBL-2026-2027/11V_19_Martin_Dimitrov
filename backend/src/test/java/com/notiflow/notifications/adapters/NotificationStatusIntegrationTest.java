package com.notiflow.notifications.adapters;

import com.notiflow.support.IntegrationTest;
import com.notiflow.support.TestApi;
import com.notiflow.support.TestBusiness;
import com.notiflow.support.TestBusinesses;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class NotificationStatusIntegrationTest {

    static final String PATH = "/api/v1/notifications/{id}";

    @Autowired
    TestApi api;
    @Autowired
    TestBusinesses businesses;

    @Test
    void showsTheStatusOnlyToItsBusiness() throws Exception {
        TestBusiness business = businesses.register();
        api.enable(business, "EMAIL", null);
        UUID id = api.sendOne(business, "EMAIL", "ana@example.com");

        api.read(business, PATH, id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.channel").value("EMAIL"))
                .andExpect(jsonPath("$.recipient").value("ana@example.com"))
                .andExpect(jsonPath("$.subject").value("Hello"))
                .andExpect(jsonPath("$.body").value("[Acme] Hi Bye"))
                .andExpect(jsonPath("$.status").value("PENDING"));
        api.read(businesses.register(), PATH, id).andExpect(status().isNotFound());
    }

    @Test
    void rejectsAMalformedId() throws Exception {
        api.read(businesses.register(), PATH, "not-a-uuid").andExpect(status().isBadRequest());
    }
}
