package com.notiflow.templates.adapters.persistence;

import com.notiflow.shared.Channel;
import com.notiflow.templates.domain.Template;
import com.notiflow.templates.domain.TemplateContent;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.MapKeyEnumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "templates")
class TemplateEntity {

    @Id
    private UUID id;
    private UUID businessId;
    private String name;
    private boolean isDefault;
    private Instant createdAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @CollectionTable(name = "template_contents", joinColumns = @JoinColumn(name = "template_id"))
    @MapKeyColumn(name = "channel")
    @MapKeyEnumerated(EnumType.STRING)
    private Map<Channel, Content> contents = new HashMap<>();

    protected TemplateEntity() {
    }

    TemplateEntity(Template template) {
        id = template.id();
        businessId = template.businessId();
        name = template.name();
        isDefault = template.isDefault();
        createdAt = template.createdAt();
        template.contents().forEach((channel, content) ->
                contents.put(channel, new Content(content.subject(), content.body())));
    }

    Template toDomain() {
        Map<Channel, TemplateContent> domainContents = new HashMap<>();
        contents.forEach((channel, content) ->
                domainContents.put(channel, new TemplateContent(content.subject(), content.body())));
        return new Template(id, businessId, name, isDefault, domainContents, createdAt);
    }

    @Embeddable
    record Content(String subject, String body) {
    }
}
