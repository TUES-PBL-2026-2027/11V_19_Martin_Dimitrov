package com.notiflow.templates.application;

import com.notiflow.shared.Channel;

import java.util.Map;
import java.util.UUID;

public interface TemplateRenderer {

    /** Uses the default template of the business when templateId is null. */
    RenderedTemplate render(UUID businessId, UUID templateId, Channel channel, Map<String, String> variables);

    record RenderedTemplate(UUID templateId, String subject, String body) {
    }
}
