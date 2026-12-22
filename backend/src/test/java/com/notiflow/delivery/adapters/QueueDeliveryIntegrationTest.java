package com.notiflow.delivery.adapters;

import com.notiflow.support.IntegrationTest;
import com.notiflow.support.TestApi;
import com.notiflow.support.TestBusiness;
import com.notiflow.support.TestBusinesses;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@IntegrationTest
class QueueDeliveryIntegrationTest {

    @Autowired
    TestApi api;
    @Autowired
    TestBusinesses businesses;
    @Autowired
    JdbcTemplate jdbc;

    @Test
    void onlyExternalNotificationsGetAJob() throws Exception {
        TestBusiness business = businesses.register();
        api.enable(business, "EMAIL", null);
        api.enable(business, "IN_APP", null);

        assertThat(jobCount(api.sendOne(business, "EMAIL", "ana@example.com"))).isEqualTo(1);
        assertThat(jobCount(api.sendOne(business, "IN_APP", "user-1"))).isZero();
    }

    private int jobCount(UUID notificationId) {
        return jdbc.queryForObject("SELECT count(*) FROM delivery_jobs WHERE notification_id = ?", Integer.class,
                notificationId);
    }
}
