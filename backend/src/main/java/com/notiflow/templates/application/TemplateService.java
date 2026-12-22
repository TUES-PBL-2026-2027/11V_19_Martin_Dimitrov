package com.notiflow.templates.application;

import com.notiflow.shared.Channel;
import com.notiflow.shared.ConflictException;
import com.notiflow.shared.NotFoundException;
import com.notiflow.templates.application.port.TemplateRepository;
import com.notiflow.templates.domain.Template;
import com.notiflow.templates.domain.TemplateContent;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class TemplateService {

    private final TemplateRepository templates;
    private final Clock clock;

    TemplateService(TemplateRepository templates, Clock clock) {
        this.templates = templates;
        this.clock = clock;
    }

    @Transactional
    public Template create(UUID businessId, Draft draft) {
        return save(new Template(UUID.randomUUID(), businessId, draft.name(), draft.isDefault(), draft.contents(),
                clock.instant()));
    }

    @Transactional
    public Template update(UUID businessId, UUID id, Draft draft) {
        Template current = get(businessId, id);
        return save(new Template(id, businessId, draft.name(), draft.isDefault(), draft.contents(),
                current.createdAt()));
    }

    @Transactional
    public void delete(UUID businessId, UUID id) {
        templates.delete(get(businessId, id));
    }

    public Template get(UUID businessId, UUID id) {
        return templates.find(businessId, id).orElseThrow(() -> new NotFoundException("Template not found"));
    }

    public List<Template> list(UUID businessId) {
        return templates.findAll(businessId);
    }

    private Template save(Template template) {
        if (templates.isNameTaken(template)) {
            throw new ConflictException("A template with this name already exists");
        }
        if (template.isDefault()) {
            templates.clearOtherDefaults(template);
        }
        templates.save(template);
        return template;
    }

    public record Draft(String name, boolean isDefault, Map<Channel, TemplateContent> contents) {
    }
}
