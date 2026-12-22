package com.notiflow.delivery.adapters;

import com.jayway.jsonpath.JsonPath;
import com.notiflow.delivery.application.DeliveryWorker;
import com.notiflow.support.IntegrationTest;
import com.notiflow.support.Mailpit;
import com.notiflow.support.TestApi;
import com.notiflow.support.TestBusiness;
import com.notiflow.support.TestBusinesses;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@IntegrationTest
class DeliveryWorkerIntegrationTest {

    @Autowired
    DeliveryWorker worker;
    @Autowired
    TestApi api;
    @Autowired
    TestBusinesses businesses;
    @Autowired
    Mailpit.Client mailpit;
    @Autowired
    JdbcTemplate jdbc;

    final String recipient = UUID.randomUUID() + "@example.com";
    TestBusiness business;

    @BeforeEach
    void startWithAnEmptyQueue() throws Exception {
        jdbc.update("DELETE FROM delivery_jobs");
        business = businesses.register();
        api.enable(business, "EMAIL", null);
    }

    @AfterEach
    void acceptEverything() {
        mailpit.acceptEverything();
    }

    @Test
    void parallelWorkersSendEveryEmailOnce() throws Exception {
        for (int i = 0; i < 12; i++) {
            api.sendOne(business, "EMAIL", recipient);
        }

        Callable<Void> run = () -> {
            worker.run();
            return null;
        };
        try (var executor = Executors.newFixedThreadPool(4)) {
            for (var result : executor.invokeAll(Collections.nCopies(4, run))) {
                result.get();
            }
        }

        assertThat(JsonPath.<Integer>read(mailpit.search(recipient), "$.messages_count")).isEqualTo(12);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM delivery_jobs WHERE completed_at IS NULL", Integer.class))
                .isZero();
    }

    @Test
    void aRejectedEmailFailsAtOnceAndATemporaryErrorIsRetried() throws Exception {
        mailpit.rejectRecipients(550);
        UUID rejected = api.sendOne(business, "EMAIL", recipient);
        worker.run();
        assertStatus(rejected, "FAILED");

        mailpit.rejectRecipients(451);
        UUID delayed = api.sendOne(business, "EMAIL", recipient);
        worker.run();
        assertStatus(delayed, "RETRYING");

        mailpit.acceptEverything();
        jdbc.update("UPDATE delivery_jobs SET next_attempt_at = now() - interval '1 second'");
        worker.run();
        assertStatus(delayed, "SENT");
        assertStatus(rejected, "FAILED");
    }

    private void assertStatus(UUID id, String status) throws Exception {
        api.read(business, "/api/v1/notifications/{id}", id).andExpect(jsonPath("$.status").value(status));
    }
}
