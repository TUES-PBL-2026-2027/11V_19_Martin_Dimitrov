package com.notiflow.notifications.adapters;

import com.jayway.jsonpath.JsonPath;
import com.notiflow.support.IntegrationTest;
import com.notiflow.support.TestApi;
import com.notiflow.support.TestBusiness;
import com.notiflow.support.TestBusinesses;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.IntFunction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class SendIntegrationTest {

    static final String BODY = """
            {"channels": [{"channel": "IN_APP", "recipient": "user-1"}, {"channel": "EMAIL", "recipient": "a@example.com"}],
             "message": {"subject": "Hello", "body": "%s"}}
            """;

    @Autowired
    TestApi api;
    @Autowired
    TestBusinesses businesses;
    @Autowired
    JdbcTemplate jdbc;

    TestBusiness business;

    @BeforeEach
    void registerBusiness() throws Exception {
        business = businesses.register();
        api.enable(business, "IN_APP", null);
        api.enable(business, "EMAIL", null);
    }

    @Test
    void storesOneNotificationPerChannel() throws Exception {
        String response = api.send(business, "key", BODY.formatted("Hi"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.notifications.length()").value(2))
                .andExpect(jsonPath("$.notifications[0].channel").value("EMAIL"))
                .andReturn().getResponse().getContentAsString();

        List<String> rows = jdbc.queryForList("""
                SELECT channel || '|' || status || '|' || rendered_body FROM notifications
                WHERE request_id = ?::uuid ORDER BY channel
                """, String.class, JsonPath.<String>read(response, "$.requestId"));
        assertThat(rows).containsExactly("EMAIL|PENDING|[Acme] Hi Bye", "IN_APP|SENT|Hi");
    }

    @Test
    void keepsTheRenderedTextWhenTheTemplateChanges() throws Exception {
        api.create(business, "/api/v1/templates", """
                {"name": "Default", "isDefault": true, "contents": {"IN_APP": {"body": "Hi {{name}}"}}}
                """).andExpect(status().isCreated());
        String body = """
                {"channels": [{"channel": "IN_APP", "recipient": "user-1"}], "variables": {"name": "Ana"}}
                """;

        api.send(business, "key", body).andExpect(status().isAccepted());
        jdbc.update("DELETE FROM templates WHERE business_id = ?", business.id());

        assertThat(jdbc.queryForObject("""
                SELECT rendered_body FROM notifications n JOIN notification_requests r ON r.id = n.request_id
                WHERE r.business_id = ?
                """, String.class, business.id())).isEqualTo("Hi Ana");
        api.send(business, "key", body).andExpect(status().isAccepted());
    }

    @Test
    void repeatsTheOriginalResultAndRejectsAnotherBody() throws Exception {
        String original = api.send(business, "key", BODY.formatted("Hi")).andReturn().getResponse().getContentAsString();

        api.send(business, "key", BODY.formatted("Hi"))
                .andExpect(status().isAccepted())
                .andExpect(content().json(original));
        api.send(business, "key", BODY.formatted("Other")).andExpect(status().isConflict());
        assertThat(notificationCount()).isEqualTo(2);
    }

    @Test
    void theSameKeyOfAnotherBusinessIsIndependent() throws Exception {
        api.send(business, "key", BODY.formatted("Hi")).andExpect(status().isAccepted());
        TestBusiness other = businesses.register();
        api.enable(other, "IN_APP", null);
        api.enable(other, "EMAIL", null);

        api.send(other, "key", BODY.formatted("Other")).andExpect(status().isAccepted());
    }

    @Test
    void parallelRequestsWithOneKeyCreateOneResult() throws Exception {
        List<MockHttpServletResponse> responses = inParallel(12, i -> BODY.formatted("Hi"));

        assertThat(responses).extracting(MockHttpServletResponse::getStatus).containsOnly(202);
        assertThat(responses.stream().map(SendIntegrationTest::requestId).distinct()).hasSize(1);
        assertThat(notificationCount()).isEqualTo(2);
    }

    @Test
    void parallelRequestsWithDifferentBodiesHaveOneWinner() throws Exception {
        List<MockHttpServletResponse> responses = inParallel(8, i -> BODY.formatted("Hi " + i));

        assertThat(responses).extracting(MockHttpServletResponse::getStatus).containsOnlyOnce(202).contains(409);
        assertThat(notificationCount()).isEqualTo(2);
    }

    @Test
    void aRejectedRequestDoesNotUseUpItsKey() throws Exception {
        String discord = "{\"channels\": [{\"channel\": \"DISCORD\"}], \"message\": {\"body\": \"Hi\"}}";
        api.send(business, "key", discord).andExpect(status().isBadRequest());

        api.enable(business, "DISCORD", "https://discord.com/api/webhooks/1/abc");

        api.send(business, "key", discord).andExpect(status().isAccepted());
    }

    @Test
    void rejectsInvalidRequests() throws Exception {
        api.create(business, "/api/v1/notifications", BODY.formatted("Hi")).andExpect(status().isBadRequest());
        api.send(business, "key", "{\"channels\": []}").andExpect(status().isBadRequest());
        api.send(business, "key", "{\"channels\": [null]}").andExpect(status().isBadRequest());
        api.send(business, "key", "{\"channels\": [{\"channel\": \"IN_APP\", \"recipient\": \"user-1\"}]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("There is no message and no default template"));
        assertThat(notificationCount()).isZero();
    }

    @ParameterizedTest
    @CsvSource({
            "TELEGRAM, '\"123456\"', 1:aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa, 4096",
            "DISCORD, null, https://discord.com/api/webhooks/1/abc, 2000"})
    void countsPrefixAndSuffixInTheLengthLimit(String channel, String recipient, String credential, int max)
            throws Exception {
        api.enable(business, channel, credential);
        String body = "{\"channels\": [{\"channel\": \"%s\", \"recipient\": %s}], \"message\": {\"body\": \"%s\"}}";
        int longest = max - "[Acme] ".length() - " Bye".length();

        api.send(business, "key", body.formatted(channel, recipient, "a".repeat(longest + 1)))
                .andExpect(status().isBadRequest());
        assertThat(notificationCount()).isZero();
        api.send(business, "key", body.formatted(channel, recipient, "a".repeat(longest)))
                .andExpect(status().isAccepted());
    }

    private int notificationCount() {
        return jdbc.queryForObject("""
                SELECT count(*) FROM notifications n JOIN notification_requests r ON r.id = n.request_id
                WHERE r.business_id = ?
                """, Integer.class, business.id());
    }

    private List<MockHttpServletResponse> inParallel(int count, IntFunction<String> body)
            throws Exception {
        List<Callable<MockHttpServletResponse>> calls = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String json = body.apply(i);
            calls.add(() -> api.send(business, "key", json).andReturn().getResponse());
        }
        List<MockHttpServletResponse> responses = new ArrayList<>();
        try (var executor = Executors.newFixedThreadPool(count)) {
            for (Future<MockHttpServletResponse> call : executor.invokeAll(calls)) {
                responses.add(call.get());
            }
        }
        return responses;
    }

    private static String requestId(MockHttpServletResponse response) {
        try {
            return JsonPath.read(response.getContentAsString(), "$.requestId");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
