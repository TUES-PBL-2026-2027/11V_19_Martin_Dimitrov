package com.notiflow.identity.adapters.persistence;

import com.notiflow.identity.application.port.ChannelConfigRepository;
import com.notiflow.identity.domain.ChannelConfig;
import com.notiflow.shared.Channel;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
class JpaChannelConfigRepository implements ChannelConfigRepository {

    private final ChannelConfigJpaRepository configs;
    private final CredentialCipher cipher;

    JpaChannelConfigRepository(ChannelConfigJpaRepository configs, CredentialCipher cipher) {
        this.configs = configs;
        this.cipher = cipher;
    }

    @Override
    public void save(ChannelConfig config) {
        ChannelConfigEntity entity = new ChannelConfigEntity();
        entity.id = config.id();
        entity.businessId = config.businessId();
        entity.channel = config.channel();
        entity.enabled = config.enabled();
        entity.createdAt = config.createdAt();
        if (config.credential() != null) {
            entity.settingsEncrypted = cipher.encrypt(config.credential(), context(entity));
        }
        configs.save(entity);
    }

    @Override
    public Optional<ChannelConfig> find(UUID businessId, Channel channel) {
        return configs.findByBusinessIdAndChannel(businessId, channel).map(this::toDomain);
    }

    private ChannelConfig toDomain(ChannelConfigEntity entity) {
        String credential = entity.settingsEncrypted == null
                ? null : cipher.decrypt(entity.settingsEncrypted, context(entity));
        return new ChannelConfig(entity.id, entity.businessId, entity.channel, entity.enabled, credential,
                entity.createdAt);
    }

    private static String context(ChannelConfigEntity entity) {
        return entity.businessId + ":" + entity.channel;
    }
}
