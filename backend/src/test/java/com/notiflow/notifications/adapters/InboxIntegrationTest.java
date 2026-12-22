package com.notiflow.notifications.adapters;

import com.jayway.jsonpath.JsonPath;
import com.notiflow.support.IntegrationTest;
import com.notiflow.support.TestApi;
import com.notiflow.support.TestBusiness;
import com.notiflow.support.TestBusinesses;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class InboxIntegrationTest {

    static final String INBOX = "/api/v1/inbox?recipient={recipient}";

    @Autowired
    TestApi api;
    @Autowired
    TestBusinesses businesses;

    TestBusiness business;

    @BeforeEach
    void registerBusiness() throws Exception {
        business = businesses.register();
        api.enable(business, "IN_APP", null);
    }

    @Test
    void listsMessagesOfOneRecipientNewestFirst() throws Exception {
        api.sendOne(business, "IN_APP", "user-1");
        api.send(business, "newest", """
                {"channels": [{"channel": "IN_APP", "recipient": "user-1"}], "message": {"body": "Newest"}}
                """).andExpect(status().isAccepted());
        api.sendOne(business, "IN_APP", "user-2");

        api.read(business, INBOX, "user-1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].body").value("Newest"))
                .andExpect(jsonPath("$[1].subject").value("Hello"))
                .andExpect(jsonPath("$[1].body").value("Hi"))
                .andExpect(jsonPath("$[1].readAt").isEmpty());
        api.read(business, INBOX + "&page=1&size=1", "user-1")
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].body").value("Hi"));
    }

    @Test
    void marksAMessageAsRead() throws Exception {
        api.sendOne(business, "IN_APP", "user-1");

        api.create(business, "/api/v1/inbox/" + firstMessageId() + "/read", "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readAt").isNotEmpty());

        api.read(business, INBOX, "user-1").andExpect(jsonPath("$[0].readAt").isNotEmpty());
    }

    @Test
    void anotherBusinessCannotReachTheMessages() throws Exception {
        api.sendOne(business, "IN_APP", "user-1");
        String id = firstMessageId();
        TestBusiness other = businesses.register();

        api.read(other, INBOX, "user-1").andExpect(jsonPath("$.length()").value(0));
        api.create(other, "/api/v1/inbox/" + id + "/read", "").andExpect(status().isNotFound());
        api.read(business, INBOX, "user-1").andExpect(jsonPath("$[0].readAt").isEmpty());
    }

    @Test
    void rejectsInvalidParameters() throws Exception {
        api.read(business, "/api/v1/inbox").andExpect(status().isBadRequest());
        api.read(business, INBOX + "&size=101", "user-1").andExpect(status().isBadRequest());
        api.read(business, INBOX + "&page=-1", "user-1").andExpect(status().isBadRequest());
    }

    private String firstMessageId() throws Exception {
        String response = api.read(business, INBOX, "user-1").andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$[0].id");
    }
}
