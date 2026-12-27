package com.notiflow.identity.adapters;

import com.notiflow.support.DashboardClient;
import com.notiflow.support.IntegrationTest;
import com.notiflow.support.TestBusiness;
import com.notiflow.support.TestBusinesses;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class LoginLimitIntegrationTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    TestBusinesses businesses;

    @Test
    void limitsFailedAttemptsPerEmailFromAnyIp() throws Exception {
        TestBusiness business = businesses.register();
        failLogins(5, business.email());

        assertLimited(newClient().login(business.email().toUpperCase(), TestBusiness.PASSWORD));
        newClient().login(businesses.register().email(), TestBusiness.PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void limitsFailedAttemptsPerIpForAnyEmail() throws Exception {
        TestBusiness business = businesses.register();
        String ip = "192.0.2.1";
        for (int i = 0; i < 20; i++) {
            newClient().withIp(ip).login(UUID.randomUUID() + "@acme.com", "wrong").andExpect(status().isUnauthorized());
        }

        for (int i = 0; i < 6; i++) {
            assertLimited(newClient().withIp(ip).login(business.email(), TestBusiness.PASSWORD));
        }
        newClient().login(business.email(), TestBusiness.PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void aSuccessfulLoginResetsTheCounterOfItsEmail() throws Exception {
        TestBusiness business = businesses.register();
        failLogins(4, business.email());
        newClient().login(business.email(), TestBusiness.PASSWORD).andExpect(status().isNoContent());

        failLogins(5, business.email());
        assertLimited(newClient().login(business.email(), TestBusiness.PASSWORD));
    }

    @Test
    void successfulLoginsAreNotCountedButDoNotResetTheIp() throws Exception {
        TestBusiness business = businesses.register();
        String ip = "192.0.2.2";
        for (int i = 0; i < 19; i++) {
            newClient().withIp(ip).login(UUID.randomUUID() + "@acme.com", "wrong").andExpect(status().isUnauthorized());
        }
        for (int i = 0; i < 6; i++) {
            newClient().withIp(ip).login(business.email(), TestBusiness.PASSWORD).andExpect(status().isNoContent());
        }

        newClient().withIp(ip).login(business.email(), "wrong").andExpect(status().isUnauthorized());
        assertLimited(newClient().withIp(ip).login(business.email(), TestBusiness.PASSWORD));
    }

    private void failLogins(int count, String email) throws Exception {
        for (int i = 0; i < count; i++) {
            newClient().login(email, "wrong").andExpect(status().isUnauthorized());
        }
    }

    private DashboardClient newClient() {
        return new DashboardClient(mvc);
    }

    private static void assertLimited(ResultActions result) throws Exception {
        String retryAfter = result.andExpect(status().isTooManyRequests())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andReturn().getResponse().getHeader("Retry-After");
        assertThat(Integer.parseInt(retryAfter)).isBetween(1, 900);
    }
}
