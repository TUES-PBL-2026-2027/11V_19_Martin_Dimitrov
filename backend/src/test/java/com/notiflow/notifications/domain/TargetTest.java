package com.notiflow.notifications.domain;

import com.notiflow.shared.Channel;
import com.notiflow.shared.InvalidRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TargetTest {

    @ParameterizedTest
    @CsvSource({
            "EMAIL, ana@example.com",
            "TELEGRAM, 123456",
            "TELEGRAM, -100123456",
            "TELEGRAM, @my_channel",
            "IN_APP, user-1",
            "DISCORD,"})
    void acceptsValidRecipients(Channel channel, String recipient) {
        assertThat(new Target(channel, recipient).recipient()).isEqualTo(recipient);
    }

    @ParameterizedTest
    @CsvSource({
            "EMAIL,",
            "EMAIL, ana",
            "EMAIL, 'a@example.com,b@example.com'",
            "EMAIL, Ana <a@example.com>",
            "TELEGRAM,",
            "TELEGRAM, ana",
            "IN_APP,",
            "IN_APP, ' '",
            "DISCORD, somebody"})
    void rejectsMissingOrInvalidRecipients(Channel channel, String recipient) {
        assertThatThrownBy(() -> new Target(channel, recipient)).isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void rejectsTooLongRecipients() {
        assertThatThrownBy(() -> new Target(Channel.IN_APP, "a".repeat(256)))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> new Target(Channel.EMAIL, "a".repeat(250) + "@example.com"))
                .isInstanceOf(InvalidRequestException.class);
    }
}
