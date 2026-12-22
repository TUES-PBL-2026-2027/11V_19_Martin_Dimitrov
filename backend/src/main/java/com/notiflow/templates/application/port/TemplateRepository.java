package com.notiflow.templates.application.port;

import com.notiflow.templates.domain.Template;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TemplateRepository {

    void save(Template template);

    void delete(Template template);

    void clearOtherDefaults(Template newDefault);

    Optional<Template> find(UUID businessId, UUID id);

    Optional<Template> findDefault(UUID businessId);

    List<Template> findAll(UUID businessId);

    boolean isNameTaken(Template template);
}
