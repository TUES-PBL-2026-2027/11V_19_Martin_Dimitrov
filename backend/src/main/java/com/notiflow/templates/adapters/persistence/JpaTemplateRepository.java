package com.notiflow.templates.adapters.persistence;

import com.notiflow.templates.application.port.TemplateRepository;
import com.notiflow.templates.domain.Template;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
class JpaTemplateRepository implements TemplateRepository {

    private final TemplateJpaRepository templates;

    JpaTemplateRepository(TemplateJpaRepository templates) {
        this.templates = templates;
    }

    @Override
    public void save(Template template) {
        templates.save(new TemplateEntity(template));
    }

    @Override
    public void delete(Template template) {
        templates.deleteById(template.id());
    }

    @Override
    public void clearOtherDefaults(Template newDefault) {
        templates.clearOtherDefaults(newDefault.businessId(), newDefault.id());
    }

    @Override
    public Optional<Template> find(UUID businessId, UUID id) {
        return templates.findByBusinessIdAndId(businessId, id).map(TemplateEntity::toDomain);
    }

    @Override
    public Optional<Template> findDefault(UUID businessId) {
        return templates.findByBusinessIdAndIsDefaultTrue(businessId).map(TemplateEntity::toDomain);
    }

    @Override
    public List<Template> findAll(UUID businessId) {
        return templates.findByBusinessIdOrderByName(businessId).stream().map(TemplateEntity::toDomain).toList();
    }

    @Override
    public boolean isNameTaken(Template template) {
        return templates.existsByBusinessIdAndNameAndIdNot(template.businessId(), template.name(), template.id());
    }
}
