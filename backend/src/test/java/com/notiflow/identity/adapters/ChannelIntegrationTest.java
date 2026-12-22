package com.notiflow.identity.adapters;

import com.notiflow.identity.application.port.ChannelConfigRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class ChannelIntegrationTest {

    static final String TOKEN = "123456:" + "a".repeat(35);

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

    private ResultActions update(TestBusiness business, String channel, String body) throws Exception {
        return mvc.perform(put("/api/v1/channels/" + channel).header("X-API-Key", business.apiKey())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
