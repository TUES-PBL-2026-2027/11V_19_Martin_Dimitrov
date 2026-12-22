package com.notiflow.notifications.application;

import com.notiflow.notifications.domain.Message;
import com.notiflow.notifications.domain.Target;
import com.notiflow.shared.Channel;
import com.notiflow.shared.InvalidRequestException;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SendCommandTest {

    static final Target INBOX = new Target(Channel.IN_APP, "user-1");
    static final Target EMAIL = new Target(Channel.EMAIL, "ana@example.com");
    static final Message MESSAGE = new Message(null, "Hi");

    @Test
    void rejectsInvalidCombinations() {
        assertInvalid(List.of(), MESSAGE, null);
        assertInvalid(List.of(INBOX, new Target(Channel.IN_APP, "user-2")), MESSAGE, null);
        assertInvalid(List.of(INBOX), MESSAGE, UUID.randomUUID());
        assertInvalid(List.of(INBOX, EMAIL), MESSAGE, null);
    }

    @Test
    void theHashIgnoresOnlyTheOrderOfVariables() {
        SequencedMap<String, String> variables = new LinkedHashMap<>();
        variables.put("a", "1");
        variables.put("b", "2");
        String hash = new SendCommand(List.of(INBOX), null, null, variables).hash();

        assertThat(new SendCommand(List.of(INBOX), null, null, variables.reversed()).hash()).isEqualTo(hash);
        assertThat(new SendCommand(List.of(INBOX), null, null, Map.of("a", "1", "b", "3")).hash()).isNotEqualTo(hash);
        assertThat(new SendCommand(List.of(INBOX), null, UUID.randomUUID(), variables).hash()).isNotEqualTo(hash);
    }

    private static void assertInvalid(List<Target> targets, Message message, UUID templateId) {
        assertThatThrownBy(() -> new SendCommand(targets, message, templateId, Map.of()))
                .isInstanceOf(InvalidRequestException.class);
    }
}
