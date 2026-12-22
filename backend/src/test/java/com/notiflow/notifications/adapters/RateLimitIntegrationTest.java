package com.notiflow.notifications.adapters;

import com.notiflow.support.IntegrationTest;
import com.notiflow.support.TestApi;
import com.notiflow.support.TestBusiness;
import com.notiflow.support.TestBusinesses;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

@IntegrationTest
class RateLimitIntegrationTest {

    static final String BODY = """
            {"channels": [{"channel": "IN_APP", "recipient": "user-1"}], "message": {"body": "Hi"}}
            """;

    @Autowired
    TestApi api;
    @Autowired
    TestBusinesses businesses;

    @Test
    void answers429WithRetryAfterForOneBusinessOnly() throws Exception {
        TestBusiness business = businesses.register();
        api.enable(business, "IN_APP", null);

        MockHttpServletResponse response = send(business);
        for (int i = 0; i < 200 && response.getStatus() == 202; i++) {
            response = send(business);
        }

        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(response.getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        assertThat(Integer.parseInt(response.getHeader("Retry-After"))).isBetween(1, 60);
        TestBusiness other = businesses.register();
        api.enable(other, "IN_APP", null);
        assertThat(send(other).getStatus()).isEqualTo(202);
    }

    private MockHttpServletResponse send(TestBusiness business) throws Exception {
        return api.send(business, "key", BODY).andReturn().getResponse();
    }
}
