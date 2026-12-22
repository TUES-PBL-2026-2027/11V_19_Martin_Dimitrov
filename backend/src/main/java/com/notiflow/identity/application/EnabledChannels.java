package com.notiflow.identity.application;

import com.notiflow.shared.Channel;

import java.util.UUID;

public interface EnabledChannels {

    boolean isEnabled(UUID businessId, Channel channel);
}
