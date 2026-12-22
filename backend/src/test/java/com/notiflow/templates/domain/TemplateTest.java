package com.notiflow.templates.domain;

import com.notiflow.shared.Channel;
import com.notiflow.shared.InvalidRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TemplateTest {

    @Test
    void needsContent() {
        assertThatThrownBy(() -> template(Map.of())).isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void emailNeedsASubject() {
        assertThatThrownBy(() -> template(Map.of(Channel.EMAIL, new TemplateContent(" ", "Hi"))))
                .isInstanceOf(InvalidRequestException.class);
    }

    @ParameterizedTest
    @EnumSource(names = {"TELEGRAM", "DISCORD"})
    void chatChannelsCannotHaveASubject(Channel channel) {
        assertThatThrownBy(() -> template(Map.of(channel, new TemplateContent("Hello", "Hi"))))
                .isInstanceOf(InvalidRequestException.class);
        assertThat(template(Map.of(channel, new TemplateContent(null, "Hi"))).contents()).containsKey(channel);
    }

    @Test
    void inAppSubjectIsOptional() {
        assertThat(template(Map.of(Channel.IN_APP, new TemplateContent(null, "Hi"))).contents()).hasSize(1);
        assertThat(template(Map.of(Channel.IN_APP, new TemplateContent("Hello", "Hi"))).contents()).hasSize(1);
    }

    @Test
    void rendersOnlyChannelsWithContent() {
        Template template = template(Map.of(Channel.IN_APP, new TemplateContent(null, "Hi {{name}}")));

        assertThat(template.render(Channel.IN_APP, Map.of("name", "Ana")).body()).isEqualTo("Hi Ana");
        assertThatThrownBy(() -> template.render(Channel.EMAIL, Map.of("name", "Ana")))
                .isInstanceOf(InvalidRequestException.class);
    }

    private static Template template(Map<Channel, TemplateContent> contents) {
        return new Template(UUID.randomUUID(), UUID.randomUUID(), "Welcome", false, contents, Instant.EPOCH);
    }
}
