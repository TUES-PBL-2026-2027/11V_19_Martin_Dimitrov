package com.notiflow.templates.domain;

import com.notiflow.shared.Channel;
import com.notiflow.shared.InvalidRequestException;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record Template(UUID id, UUID businessId, String name, boolean isDefault,
                       Map<Channel, TemplateContent> contents, Instant createdAt) {

    public Template {
        if (contents.isEmpty()) {
            throw new InvalidRequestException("A template needs content for at least one channel");
        }
        contents.forEach(Template::validateSubject);
        contents = Map.copyOf(contents);
    }

    public TemplateContent render(Channel channel, Map<String, String> variables) {
        TemplateContent content = contents.get(channel);
        if (content == null) {
            throw new InvalidRequestException("Template '%s' has no content for %s".formatted(name, channel));
        }
        return content.render(variables);
    }

    private static void validateSubject(Channel channel, TemplateContent content) {
        boolean hasSubject = content.subject() != null && !content.subject().isBlank();
        if (channel == Channel.EMAIL && !hasSubject) {
            throw new InvalidRequestException("EMAIL content needs a subject");
        }
        if (hasSubject && !channel.hasSubject()) {
            throw new InvalidRequestException(channel + " content cannot have a subject");
        }
    }
}
