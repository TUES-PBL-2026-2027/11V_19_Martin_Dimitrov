package com.notiflow.delivery.adapters;

import com.notiflow.delivery.application.DeliveryQueue;
import com.notiflow.delivery.application.DeliveryQueue.ClaimedJob;
import com.notiflow.delivery.domain.DeliveryResult;
import com.notiflow.support.IntegrationTest;
import com.notiflow.support.TestApi;
import com.notiflow.support.TestBusiness;
import com.notiflow.support.TestBusinesses;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@IntegrationTest
class DeliveryQueueIntegrationTest {

    @Autowired
    DeliveryQueue queue;
    @Autowired
    TestApi api;
    @Autowired
    TestBusinesses businesses;
    @Autowired
    JdbcTemplate jdbc;

    TestBusiness business;

    @BeforeEach
    void startWithAnEmptyQueue() throws Exception {
        jdbc.update("DELETE FROM delivery_jobs");
        business = businesses.register();
        api.enable(business, "EMAIL", null);
    }

    @Test
    void sendsAJobOnce() throws Exception {
        UUID id = queueEmail();

        ClaimedJob claimed = queue.claimNext().orElseThrow();
        assertStatus(id, "SENDING");
        assertThat(claimed.notification().body()).isEqualTo("[Acme] Hi Bye");
        assertThat(queue.claimNext()).isEmpty();

        queue.finish(claimed, DeliveryResult.sent());
        assertStatus(id, "SENT");
        assertThat(queue.claimNext()).isEmpty();
        assertThat(attempts(id)).containsExactly("1 SENT");
    }

    @Test
    void failsAfterFiveTemporaryErrors() throws Exception {
        UUID id = queueEmail();

        for (int attempt = 1; attempt <= 5; attempt++) {
            queue.finish(queue.claimNext().orElseThrow(), DeliveryResult.temporaryFailure("HTTP 500"));
            assertThat(queue.claimNext()).isEmpty();
            assertStatus(id, attempt < 5 ? "RETRYING" : "FAILED");
            jdbc.update("UPDATE delivery_jobs SET next_attempt_at = now() - interval '1 second'");
        }

        assertThat(queue.claimNext()).isEmpty();
        assertThat(attempts(id)).hasSize(5).allMatch(attempt -> attempt.endsWith("TEMPORARY_FAILURE"));
    }

    @Test
    void parallelWorkersNeverClaimTheSameJob() throws Exception {
        for (int i = 0; i < 20; i++) {
            queueEmail();
        }

        List<Callable<List<UUID>>> workers = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            workers.add(this::claimAll);
        }
        List<UUID> claimed = new ArrayList<>();
        try (var executor = Executors.newFixedThreadPool(8)) {
            for (Future<List<UUID>> worker : executor.invokeAll(workers)) {
                claimed.addAll(worker.get());
            }
        }

        assertThat(claimed).hasSize(20).doesNotHaveDuplicates();
    }

    @Test
    void anExpiredLeaseIsReleasedAndTheLateResultIgnored() throws Exception {
        UUID id = queueEmail();
        ClaimedJob lost = queue.claimNext().orElseThrow();
        assertThat(queue.releaseNextExpired()).isFalse();

        jdbc.update("UPDATE delivery_jobs SET lease_until = now() - interval '1 second'");
        assertThat(queue.releaseNextExpired()).isTrue();
        assertStatus(id, "RETRYING");

        jdbc.update("UPDATE delivery_jobs SET next_attempt_at = now() - interval '1 second'");
        ClaimedJob current = queue.claimNext().orElseThrow();
        queue.finish(lost, DeliveryResult.permanentFailure("late"));
        assertStatus(id, "SENDING");

        queue.finish(current, DeliveryResult.sent());
        queue.finish(lost, DeliveryResult.permanentFailure("late"));
        assertStatus(id, "SENT");
        assertThat(attempts(id)).containsExactly("1 LEASE_EXPIRED", "2 SENT");
    }

    @Test
    void anExpiredLeaseThatNobodyTookIsStillOwned() throws Exception {
        UUID id = queueEmail();
        ClaimedJob claimed = queue.claimNext().orElseThrow();
        jdbc.update("UPDATE delivery_jobs SET lease_until = now() - interval '1 second'");

        queue.finish(claimed, DeliveryResult.sent());

        assertStatus(id, "SENT");
        assertThat(queue.releaseNextExpired()).isFalse();
    }

    private List<UUID> claimAll() {
        List<UUID> claimed = new ArrayList<>();
        Optional<ClaimedJob> job;
        while ((job = queue.claimNext()).isPresent()) {
            claimed.add(job.get().jobId());
        }
        return claimed;
    }

    private UUID queueEmail() throws Exception {
        return api.sendOne(business, "EMAIL", "ana@example.com");
    }

    private void assertStatus(UUID id, String status) throws Exception {
        api.read(business, "/api/v1/notifications/{id}", id).andExpect(jsonPath("$.status").value(status));
    }

    private List<String> attempts(UUID id) {
        return jdbc.queryForList("""
                SELECT attempt_number || ' ' || outcome FROM delivery_attempts
                WHERE notification_id = ? ORDER BY attempt_number
                """, String.class, id);
    }
}
