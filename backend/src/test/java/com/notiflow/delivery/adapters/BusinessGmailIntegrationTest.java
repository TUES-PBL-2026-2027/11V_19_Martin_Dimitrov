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
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
@ExtendWith(OutputCaptureExtension.class)
class BusinessGmailIntegrationTest {

    static final String PLATFORM = "notiflow@example.com";
    static final String APP_PASSWORD = "qwertyuiopasdfgh";

    @Autowired
    DeliveryWorker worker;
    @Autowired
    MockMvc mvc;
    @Autowired
    TestApi api;
    @Autowired
    TestBusinesses businesses;
    @Autowired
    Mailpit.Client mailpit;
    @Autowired
    JdbcTemplate jdbc;

    TestBusiness business;

    @BeforeEach
    void startWithAnEmptyQueue() {
        jdbc.update("DELETE FROM delivery_jobs");
        business = businesses.register();
    }

    @AfterEach
    void acceptEverything() {
        mailpit.acceptEverything();
    }

    @Test
    void everyBusinessSendsFromItsOwnAccountOrFromThePlatform() throws Exception {
        TestBusiness second = businesses.register();
        TestBusiness withoutGmail = businesses.register();
        useGmail(business, "first@gmail.com");
        useGmail(second, "second@gmail.com");
        api.enable(withoutGmail, "EMAIL", null);

        assertSentFrom(business, "first@gmail.com", "first@gmail.com");
        assertSentFrom(second, "second@gmail.com", "second@gmail.com");
        assertSentFrom(withoutGmail, PLATFORM, "");
    }

    @Test
    void usesThePlatformAgainAfterTheAccountIsRemoved() throws Exception {
        useGmail(business, "shop@gmail.com");
        mvc.perform(delete("/api/v1/channels/EMAIL/gmail-account").header("X-API-Key", business.apiKey()))
                .andExpect(status().isNoContent());

        assertSentFrom(business, PLATFORM, "");
    }

    @ParameterizedTest
    @CsvSource({
            "535, FAILED, Gmail rejected the login. Check the Gmail address and the app password",
            "454, RETRYING, The email server is not available"})
    void aRejectedLoginIsPermanentAndNeverShowsThePassword(int code, String status, String error, CapturedOutput log)
            throws Exception {
        String saved = useGmail(business, "shop@gmail.com");
        mailpit.rejectLogins(code);

        UUID id = api.sendOne(business, "EMAIL", "customer@example.com");
        worker.run();

        String details = api.read(business, "/api/v1/timeline/{id}", id).andReturn().getResponse().getContentAsString();
        assertThat(JsonPath.<String>read(details, "$.notification.status")).isEqualTo(status);
        assertThat(JsonPath.<String>read(details, "$.attempts[0].error")).startsWith(error);
        assertThat(log).contains("Email was not sent");
        assertThat(saved + details + log).doesNotContain(APP_PASSWORD);
    }

    private String useGmail(TestBusiness owner, String address) throws Exception {
        return mvc.perform(put("/api/v1/channels/EMAIL").header("X-API-Key", owner.apiKey())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"enabled": true, "gmailAddress": "%s", "gmailAppPassword": "%s"}
                                """.formatted(address, APP_PASSWORD)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private void assertSentFrom(TestBusiness owner, String address, String smtpUser) throws Exception {
        String recipient = UUID.randomUUID() + "@example.com";
        api.sendOne(owner, "EMAIL", recipient);
        worker.run();

        String found = mailpit.search(recipient);
        assertThat(JsonPath.<Integer>read(found, "$.messages_count")).isEqualTo(1);
        assertThat(JsonPath.<String>read(found, "$.messages[0].From.Address")).isEqualTo(address);
        assertThat(JsonPath.<String>read(found, "$.messages[0].Username")).isEqualTo(smtpUser);
    }
}
