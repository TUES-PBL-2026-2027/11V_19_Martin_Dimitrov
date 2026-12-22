package com.notiflow.identity.adapters.persistence;

import com.notiflow.shared.Channel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

interface ChannelConfigJpaRepository extends JpaRepository<ChannelConfigEntity, UUID> {

    Optional<ChannelConfigEntity> findByBusinessIdAndChannel(UUID businessId, Channel channel);
}
