package com.notiflow.templates.application;

import com.notiflow.shared.Channel;
import com.notiflow.shared.InvalidRequestException;
import com.notiflow.templates.application.port.TemplateRepository;
import com.notiflow.templates.domain.Template;
import com.notiflow.templates.domain.TemplateContent;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

@Service
class RenderTemplate implements TemplateRenderer {

    private final TemplateRepository templates;

    RenderTemplate(TemplateRepository templates) {
        this.templates = templates;
    }

    @Override
    public RenderedTemplate render(UUID businessId, UUID templateId, Channel channel, Map<String, String> variables) {
        Template template = templateId == null ? findDefault(businessId) : find(businessId, templateId);
        TemplateContent content = template.render(channel, variables);
        return new RenderedTemplate(template.id(), content.subject(), content.body());
    }

    private Template findDefault(UUID businessId) {
        return templates.findDefault(businessId)
                .orElseThrow(() -> new InvalidRequestException("There is no message and no default template"));
    }

    private Template find(UUID businessId, UUID templateId) {
        return templates.find(businessId, templateId)
                .orElseThrow(() -> new InvalidRequestException("Unknown template"));
    }
}
