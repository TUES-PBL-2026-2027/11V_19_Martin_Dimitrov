package com.notiflow.timeline.adapters;

import com.notiflow.delivery.application.DeliveryQueue;
import com.notiflow.delivery.domain.DeliveryResult;
import com.notiflow.support.IntegrationTest;
import com.notiflow.support.TestApi;
import com.notiflow.support.TestBusiness;
import com.notiflow.support.TestBusinesses;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.json.JsonCompareMode;

import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class TimelineIntegrationTest {

    static final String TIMELINE = "/api/v1/timeline";
    static final String STATISTICS = "/api/v1/statistics";

    @Autowired
    TestApi api;
    @Autowired
    TestBusinesses businesses;
    @Autowired
    DeliveryQueue queue;
    @Autowired
    JdbcTemplate jdbc;

    TestBusiness business;

    @BeforeEach
    void registerBusiness() throws Exception {
        jdbc.update("DELETE FROM delivery_jobs");
        business = businesses.register();
        api.enable(business, "EMAIL", null);
        api.enable(business, "IN_APP", null);
    }

    @Test
    void listsAndFiltersNewestFirst() throws Exception {
        UUID first = api.sendOne(business, "EMAIL", "ana@example.com");
        UUID second = api.sendOne(business, "IN_APP", "user-1");

        api.read(business, TIMELINE)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(second.toString()))
                .andExpect(jsonPath("$[1].id").value(first.toString()));
        api.read(business, TIMELINE + "?channel=EMAIL")
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("PENDING"));
        api.read(business, TIMELINE + "?status=SENT")
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].channel").value("IN_APP"));
        api.read(business, TIMELINE + "?channel=EMAIL&status=SENT").andExpect(jsonPath("$.length()").value(0));
        api.read(business, TIMELINE + "?page=1&size=1").andExpect(jsonPath("$[0].id").value(first.toString()));
    }

    @Test
    void showsTheAttemptsOfANotification() throws Exception {
        UUID id = api.sendOne(business, "EMAIL", "ana@example.com");
        queue.finish(queue.claimNext().orElseThrow(), DeliveryResult.temporaryFailure("HTTP 500"));
        jdbc.update("UPDATE delivery_jobs SET next_attempt_at = now() - interval '1 second'");
        queue.finish(queue.claimNext().orElseThrow(), DeliveryResult.sent());

        api.read(business, TIMELINE + "/{id}", id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notification.status").value("SENT"))
                .andExpect(jsonPath("$.attempts.length()").value(2))
                .andExpect(jsonPath("$.attempts[0].number").value(1))
                .andExpect(jsonPath("$.attempts[0].outcome").value("TEMPORARY_FAILURE"))
                .andExpect(jsonPath("$.attempts[0].error").value("HTTP 500"))
                .andExpect(jsonPath("$.attempts[1].outcome").value("SENT"));
    }

    @Test
    void countsByChannelAndStatus() throws Exception {
        api.sendOne(business, "IN_APP", "user-1");
        api.sendOne(business, "IN_APP", "user-2");
        api.sendOne(business, "EMAIL", "ana@example.com");

        api.read(business, STATISTICS)
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [{"channel": "EMAIL", "status": "PENDING", "count": 1},
                         {"channel": "IN_APP", "status": "SENT", "count": 2}]
                        """, JsonCompareMode.STRICT));
        api.read(business, STATISTICS + "?from=2020-01-01T00:00:00Z&to=2020-02-01T00:00:00Z")
                .andExpect(jsonPath("$.length()").value(0));
        api.read(business, STATISTICS + "?from=2020-02-01T00:00:00Z&to=2020-01-01T00:00:00Z")
                .andExpect(status().isBadRequest());
        api.read(business, STATISTICS + "?from=yesterday").andExpect(status().isBadRequest());
        api.read(businesses.register(), STATISTICS).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void anotherBusinessSeesNothing() throws Exception {
        UUID id = api.sendOne(business, "IN_APP", "user-1");
        TestBusiness other = businesses.register();

        api.read(other, TIMELINE).andExpect(jsonPath("$.length()").value(0));
        api.read(other, TIMELINE + "/{id}", id).andExpect(status().isNotFound());
    }

    @Test
    void rejectsInvalidFilters() throws Exception {
        api.read(business, TIMELINE + "?status=UNKNOWN").andExpect(status().isBadRequest());
        api.read(business, TIMELINE + "?channel=SMS").andExpect(status().isBadRequest());
        api.read(business, TIMELINE + "?size=101").andExpect(status().isBadRequest());
    }
}
