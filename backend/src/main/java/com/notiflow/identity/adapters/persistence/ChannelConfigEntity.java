package com.notiflow.identity.adapters.persistence;

import com.notiflow.shared.Channel;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "channel_configs")
class ChannelConfigEntity {

    @Id
    UUID id;
    UUID businessId;
    @Enumerated(EnumType.STRING)
    Channel channel;
    boolean enabled;
    byte[] settingsEncrypted;
    Instant createdAt;
}
