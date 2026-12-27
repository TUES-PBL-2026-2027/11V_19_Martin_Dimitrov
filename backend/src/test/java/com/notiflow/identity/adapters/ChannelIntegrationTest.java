package com.notiflow.identity.adapters;

import com.notiflow.identity.application.port.ChannelConfigRepository;
import com.notiflow.identity.domain.GmailAccount;
import com.notiflow.shared.Channel;
import com.notiflow.support.IntegrationTest;
import com.notiflow.support.TestBusiness;
import com.notiflow.support.TestBusinesses;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class ChannelIntegrationTest {

    static final String TOKEN = "123456:" + "a".repeat(35);
    static final String GMAIL = """
            {"enabled": true, "gmailAddress": "shop@gmail.com", "gmailAppPassword": "abcd efgh ijkl mnop"}""";

    @Autowired
    MockMvc mvc;
    @Autowired
    TestBusinesses businesses;
    @Autowired
    ChannelConfigRepository configs;
    @Autowired
    JdbcTemplate jdbc;

    @Test
    void storesTheCredentialEncryptedAndNeverReturnsIt() throws Exception {
        TestBusiness business = businesses.register();

        update(business, "TELEGRAM", "{\"enabled\": true, \"credential\": \"%s\"}".formatted(TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.hasCredential").value(true))
                .andExpect(content().string(not(containsString(TOKEN))));

        byte[] stored = jdbc.queryForObject(
                "SELECT settings_encrypted FROM channel_configs WHERE business_id = ?", byte[].class, business.id());
        assertThat(new String(stored, StandardCharsets.ISO_8859_1)).doesNotContain(TOKEN);
        assertThat(configs.find(business.id(), Channel.TELEGRAM).orElseThrow().credential()).isEqualTo(TOKEN);
    }

    @Test
    void changesOnlyTheChannelsOfItsOwnBusiness() throws Exception {
        TestBusiness business = businesses.register();
        TestBusiness other = businesses.register();

        update(business, "EMAIL", "{\"enabled\": true}").andExpect(status().isOk());

        mvc.perform(get("/api/v1/channels").header("X-API-Key", business.apiKey()))
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[?(@.channel == 'EMAIL')].enabled").value(true));
        mvc.perform(get("/api/v1/channels").header("X-API-Key", other.apiKey()))
                .andExpect(jsonPath("$[?(@.channel == 'EMAIL')].enabled").value(false));
    }

    @Test
    void rejectsInvalidRequests() throws Exception {
        TestBusiness business = businesses.register();

        update(business, "TELEGRAM", "{\"enabled\": true}").andExpect(status().isBadRequest());
        update(business, "EMAIL", "{}").andExpect(status().isBadRequest());
        update(business, "SMS", "{\"enabled\": true}").andExpect(status().isBadRequest());
    }

    @Test
    void storesTheGmailAccountEncryptedAndReturnsOnlyItsAddress() throws Exception {
        TestBusiness business = businesses.register();
        TestBusiness other = businesses.register();

        update(business, "EMAIL", GMAIL).andExpect(status().isOk())
                .andExpect(jsonPath("$.gmailAddress").value("shop@gmail.com"))
                .andExpect(content().string(not(containsString("abcd"))));
        update(business, "EMAIL", "{\"enabled\": false}").andExpect(status().isOk());

        byte[] stored = jdbc.queryForObject(
                "SELECT settings_encrypted FROM channel_configs WHERE business_id = ?", byte[].class, business.id());
        assertThat(new String(stored, StandardCharsets.ISO_8859_1)).doesNotContain("shop@gmail.com", "abcd");
        assertThat(configs.find(business.id(), Channel.EMAIL).orElseThrow().gmailAccount())
                .contains(new GmailAccount("shop@gmail.com", "abcdefghijklmnop"));
        channels(business).andExpect(jsonPath("$[?(@.channel == 'EMAIL')].gmailAddress").value("shop@gmail.com"))
                .andExpect(content().string(not(containsString("abcd"))));
        channels(other).andExpect(content().string(not(containsString("shop@gmail.com"))));
    }

    @Test
    void removesOnlyTheGmailAccountOfItsOwnBusiness() throws Exception {
        TestBusiness business = businesses.register();
        TestBusiness other = businesses.register();
        update(business, "EMAIL", GMAIL);
        update(other, "EMAIL", GMAIL);

        mvc.perform(delete("/api/v1/channels/EMAIL/gmail-account").header("X-API-Key", business.apiKey()))
                .andExpect(status().isNoContent());

        var removed = configs.find(business.id(), Channel.EMAIL).orElseThrow();
        assertThat(removed.credential()).isNull();
        assertThat(removed.enabled()).isTrue();
        assertThat(configs.find(other.id(), Channel.EMAIL).orElseThrow().gmailAccount()).isPresent();
        mvc.perform(delete("/api/v1/channels/EMAIL/gmail-account")).andExpect(status().isForbidden());
    }

    @Test
    void rejectsAnInvalidGmailAccountWithoutReturningThePassword() throws Exception {
        TestBusiness business = businesses.register();

        update(business, "EMAIL", "{\"enabled\": true, \"gmailAddress\": \"shop@gmail.com\"}")
                .andExpect(status().isBadRequest());
        update(business, "TELEGRAM", GMAIL).andExpect(status().isBadRequest());
        for (String password : List.of("wrong-secret", "secret".repeat(10))) {
            update(business, "EMAIL", GMAIL.replace("abcd efgh ijkl mnop", password))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().string(not(containsString("secret"))));
        }
    }

    private ResultActions channels(TestBusiness business) throws Exception {
        return mvc.perform(get("/api/v1/channels").header("X-API-Key", business.apiKey()));
    }

    private ResultActions update(TestBusiness business, String channel, String body) throws Exception {
        return mvc.perform(put("/api/v1/channels/" + channel).header("X-API-Key", business.apiKey())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
