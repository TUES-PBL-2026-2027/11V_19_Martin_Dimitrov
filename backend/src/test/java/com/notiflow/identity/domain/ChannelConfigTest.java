package com.notiflow.identity.domain;

import com.notiflow.shared.Channel;
import com.notiflow.shared.InvalidRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ChannelConfigTest {

    static final String TOKEN = "123456:" + "a".repeat(35);

    @ParameterizedTest
    @EnumSource(names = {"EMAIL", "IN_APP"})
    void emailAndInAppNeedNoCredential(Channel channel) {
        assertThat(config(channel).withEnabled(true).enabled()).isTrue();
        assertThatThrownBy(() -> config(channel).withCredential(TOKEN)).isInstanceOf(InvalidRequestException.class);
    }

    @ParameterizedTest
    @EnumSource(names = {"TELEGRAM", "DISCORD"})
    void telegramAndDiscordNeedACredentialToBeEnabled(Channel channel) {
        assertThatThrownBy(() -> config(channel).withEnabled(true)).isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void enablesTelegramWithAToken() {
        ChannelConfig config = config(Channel.TELEGRAM).withCredential(TOKEN).withEnabled(true);

        assertThat(config.enabled()).isTrue();
        assertThat(config.credential()).isEqualTo(TOKEN);
        assertThat(config.toString()).doesNotContain(TOKEN);
    }

    @Test
    void onlyEmailUsesAGmailAccount() {
        GmailAccount account = new GmailAccount("shop@gmail.com", "abcdefghijklmnop");
        ChannelConfig config = config(Channel.EMAIL).withGmailAccount(account).withEnabled(true);

        assertThat(config.gmailAccount()).contains(account);
        assertThat(config.withoutCredential().gmailAccount()).isEmpty();
        assertThat(config.withoutCredential().enabled()).isTrue();
        assertThat(config(Channel.TELEGRAM).withCredential(TOKEN).gmailAccount()).isEmpty();
        assertThatThrownBy(() -> config(Channel.TELEGRAM).withGmailAccount(account))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void acceptsADiscordWebhook() {
        String url = "https://discord.com/api/webhooks/123/abc_DEF-1";

        assertThat(config(Channel.DISCORD).withCredential(url).credential()).isEqualTo(url);
    }

    @ParameterizedTest
    @CsvSource({
            "TELEGRAM, not-a-token",
            "TELEGRAM, 1:short",
            "DISCORD, http://discord.com/api/webhooks/123/abc",
            "DISCORD, https://discord.com.evil.example/api/webhooks/123/abc",
            "DISCORD, https://localhost/api/webhooks/123/abc",
            "DISCORD, https://discord.com/api/webhooks/123/abc?wait=true"})
    void rejectsAnInvalidCredentialWithoutPrintingIt(Channel channel, String credential) {
        assertThatThrownBy(() -> config(channel).withCredential(credential))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageNotContaining(credential);
    }

    private static ChannelConfig config(Channel channel) {
        return ChannelConfig.disabled(UUID.randomUUID(), channel, Instant.EPOCH);
    }
}
