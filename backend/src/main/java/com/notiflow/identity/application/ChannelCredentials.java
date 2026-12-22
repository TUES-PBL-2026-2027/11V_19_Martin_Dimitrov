package com.notiflow.identity.application;

import com.notiflow.shared.Channel;

import java.util.UUID;

public interface ChannelCredentials {

    /** The decrypted Telegram bot token or Discord webhook URL. */
    String credential(UUID businessId, Channel channel);
}
