package com.notiflow.identity.application.port;

import com.notiflow.identity.domain.ChannelConfig;
import com.notiflow.shared.Channel;

import java.util.Optional;
import java.util.UUID;

public interface ChannelConfigRepository {

    void save(ChannelConfig config);

    Optional<ChannelConfig> find(UUID businessId, Channel channel);
}
