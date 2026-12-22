package com.notiflow.delivery.adapters.channels;

import com.notiflow.delivery.application.port.ChannelSender;
import com.notiflow.identity.application.ChannelCredentials;
import com.notiflow.notifications.application.NotificationDelivery.OutboundNotification;
import com.notiflow.shared.Channel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Map;

@Component
class DiscordSender implements ChannelSender {

    private final ChannelHttpClient http;
    private final ChannelCredentials credentials;
    private final String baseUrl;

    DiscordSender(ChannelHttpClient http, ChannelCredentials credentials,
                  @Value("${notiflow.discord-url}") String baseUrl) {
        this.http = http;
        this.credentials = credentials;
        this.baseUrl = baseUrl;
    }

    @Override
    public Channel channel() {
        return Channel.DISCORD;
    }

    // Only the path of the stored webhook is used, so requests always go to the configured server.
    @Override
    public void send(OutboundNotification notification) {
        String webhook = credentials.credential(notification.businessId(), Channel.DISCORD);
        http.postJson(URI.create(baseUrl + URI.create(webhook).getPath()), Map.of("content", notification.body()));
    }
}
