package com.notiflow.templates.application;

import com.notiflow.shared.Channel;
import com.notiflow.shared.ConflictException;
import com.notiflow.shared.NotFoundException;
import com.notiflow.templates.application.port.TemplateRepository;
import com.notiflow.templates.domain.Template;
import com.notiflow.templates.domain.TemplateContent;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TemplateServiceTest {

    static final UUID BUSINESS_ID = UUID.randomUUID();

    final TemplateRepository templates = mock();
    final TemplateService service = new TemplateService(templates, Clock.systemUTC());

    @Test
    void aNewDefaultReplacesTheOldOneBeforeItIsSaved() {
        Template template = service.create(BUSINESS_ID, draft("Welcome", true));

        var order = inOrder(templates);
        order.verify(templates).clearOtherDefaults(template);
        order.verify(templates).save(template);
    }

    @Test
    void anOrdinaryTemplateKeepsTheCurrentDefault() {
        service.create(BUSINESS_ID, draft("Welcome", false));

        verify(templates, never()).clearOtherDefaults(any());
    }

    @Test
    void rejectsATakenName() {
        when(templates.isNameTaken(any())).thenReturn(true);

        assertThatThrownBy(() -> service.create(BUSINESS_ID, draft("Welcome", true)))
                .isInstanceOf(ConflictException.class);
        verify(templates, never()).save(any());
    }

    @Test
    void updateKeepsTheIdAndCreationTime() {
        Template current = service.create(BUSINESS_ID, draft("Welcome", false));
        when(templates.find(BUSINESS_ID, current.id())).thenReturn(Optional.of(current));

        Template updated = service.update(BUSINESS_ID, current.id(), draft("Goodbye", false));

        assertThat(updated.name()).isEqualTo("Goodbye");
        assertThat(updated.id()).isEqualTo(current.id());
        assertThat(updated.createdAt()).isEqualTo(current.createdAt());
        verify(templates).save(updated);
    }

    @Test
    void failsForAnUnknownTemplate() {
        UUID id = UUID.randomUUID();

        assertThatThrownBy(() -> service.get(BUSINESS_ID, id)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.delete(BUSINESS_ID, id)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.update(BUSINESS_ID, id, draft("Welcome", false)))
                .isInstanceOf(NotFoundException.class);
    }

    private static TemplateService.Draft draft(String name, boolean isDefault) {
        return new TemplateService.Draft(name, isDefault, Map.of(Channel.IN_APP, new TemplateContent(null, "Hi")));
    }
}
