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
class TelegramSender implements ChannelSender {

    private final ChannelHttpClient http;
    private final ChannelCredentials credentials;
    private final String baseUrl;

    TelegramSender(ChannelHttpClient http, ChannelCredentials credentials,
                   @Value("${notiflow.telegram-url}") String baseUrl) {
        this.http = http;
        this.credentials = credentials;
        this.baseUrl = baseUrl;
    }

    @Override
    public Channel channel() {
        return Channel.TELEGRAM;
    }

    @Override
    public void send(OutboundNotification notification) {
        String token = credentials.credential(notification.businessId(), Channel.TELEGRAM);
        http.postJson(URI.create(baseUrl + "/bot" + token + "/sendMessage"),
                Map.of("chat_id", notification.recipient(), "text", notification.body()));
    }
}
