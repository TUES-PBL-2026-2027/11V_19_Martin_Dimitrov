package com.notiflow.timeline.adapters;

import com.notiflow.notifications.domain.event.NotificationStatusChanged;
import com.notiflow.shared.Channel;
import com.notiflow.support.IntegrationTest;
import com.notiflow.support.TestApi;
import com.notiflow.support.TestBusiness;
import com.notiflow.support.TestBusinesses;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class StatusStreamIntegrationTest {

    static final String EVENTS = "/api/v1/timeline/events";

    @Autowired
    MockMvc mvc;
    @Autowired
    TestApi api;
    @Autowired
    TestBusinesses businesses;
    @Autowired
    ApplicationEventPublisher events;
    @Autowired
    TransactionTemplate transaction;

    @Test
    void streamsStatusesOnlyToTheirBusiness() throws Exception {
        TestBusiness business = businesses.register();
        api.enable(business, "IN_APP", null);
        MockHttpServletResponse stream = connect(business);
        MockHttpServletResponse otherStream = connect(businesses.register());

        UUID id = api.sendOne(business, "IN_APP", "user-1");

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(stream.getContentAsString())
                .contains("event:status").contains(id.toString()).contains("\"status\":\"SENT\""));
        assertThat(otherStream.getContentAsString()).doesNotContain("event:status");
    }

    @Test
    void sendsNothingForARolledBackChange() throws Exception {
        TestBusiness business = businesses.register();
        MockHttpServletResponse stream = connect(business);

        transaction.executeWithoutResult(status -> {
            events.publishEvent(event(business, "FAILED"));
            status.setRollbackOnly();
        });
        transaction.executeWithoutResult(status -> events.publishEvent(event(business, "SENT")));

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                assertThat(stream.getContentAsString()).contains("SENT"));
        assertThat(stream.getContentAsString()).doesNotContain("FAILED");
    }

    @Test
    void needsAuthentication() throws Exception {
        mvc.perform(get(EVENTS)).andExpect(status().isUnauthorized());
    }

    private MockHttpServletResponse connect(TestBusiness business) throws Exception {
        return api.read(business, EVENTS)
                .andExpect(status().isOk())
                .andExpect(request().asyncStarted())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM))
                .andReturn().getResponse();
    }

    private static NotificationStatusChanged event(TestBusiness business, String status) {
        return new NotificationStatusChanged(business.id(), UUID.randomUUID(), Channel.EMAIL, status, Instant.EPOCH);
    }
}
