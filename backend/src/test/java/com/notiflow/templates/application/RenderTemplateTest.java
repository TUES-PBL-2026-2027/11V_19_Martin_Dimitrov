package com.notiflow.templates.application;

import com.notiflow.shared.Channel;
import com.notiflow.shared.InvalidRequestException;
import com.notiflow.templates.application.port.TemplateRepository;
import com.notiflow.templates.domain.Template;
import com.notiflow.templates.domain.TemplateContent;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RenderTemplateTest {

    static final UUID BUSINESS_ID = UUID.randomUUID();

    final TemplateRepository templates = mock();
    final RenderTemplate renderer = new RenderTemplate(templates);
    final Template template = new Template(UUID.randomUUID(), BUSINESS_ID, "Welcome", true,
            Map.of(Channel.IN_APP, new TemplateContent(null, "Hi")), Instant.EPOCH);

    @Test
    void usesTheDefaultTemplateWhenNoneIsGiven() {
        when(templates.findDefault(BUSINESS_ID)).thenReturn(Optional.of(template));

        assertThat(renderer.render(BUSINESS_ID, null, Channel.IN_APP, Map.of()).templateId()).isEqualTo(template.id());
    }

    @Test
    void failsWithoutADefaultOrForAnUnknownTemplate() {
        assertThatThrownBy(() -> renderer.render(BUSINESS_ID, null, Channel.IN_APP, Map.of()))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> renderer.render(BUSINESS_ID, template.id(), Channel.IN_APP, Map.of()))
                .isInstanceOf(InvalidRequestException.class);
    }
}
