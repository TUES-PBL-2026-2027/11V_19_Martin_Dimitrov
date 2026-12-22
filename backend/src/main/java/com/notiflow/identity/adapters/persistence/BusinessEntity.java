package com.notiflow.identity.adapters.persistence;

import com.notiflow.identity.domain.Business;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.DynamicUpdate;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

// Only changed columns are written, so a profile update cannot undo a parallel key rotation.
@DynamicUpdate
@Entity
@Table(name = "business")
class BusinessEntity {

    @Id
    private UUID id;
    private String loginEmail;
    private String passwordHash;
    private String companyName;
    private String messagePrefix;
    private String messageSuffix;
    private String apiKeyPrefix;
    private String apiKeyHash;
    private List<String> allowedOrigins;
    private Instant createdAt;

    protected BusinessEntity() {
    }

    BusinessEntity(Business business) {
        id = business.id();
        loginEmail = business.loginEmail();
        passwordHash = business.passwordHash();
        companyName = business.companyName();
        messagePrefix = business.messagePrefix();
        messageSuffix = business.messageSuffix();
        apiKeyPrefix = business.apiKeyPrefix();
        apiKeyHash = business.apiKeyHash();
        allowedOrigins = business.allowedOrigins();
        createdAt = business.createdAt();
    }

    Business toDomain() {
        return new Business(id, loginEmail, passwordHash, companyName, messagePrefix, messageSuffix,
                apiKeyPrefix, apiKeyHash, List.copyOf(allowedOrigins), createdAt);
    }
}
