package com.notiflow.delivery.adapters.channels;

import com.jayway.jsonpath.JsonPath;
import com.notiflow.identity.application.ChannelCredentials;
import com.notiflow.notifications.application.NotificationDelivery.OutboundNotification;
import com.notiflow.shared.Channel;
import com.notiflow.support.TestHttpServer;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TelegramSenderTest {

    @Test
    void sendsTheTextToTheChatWithTheTokenOfTheBusiness() {
        UUID businessId = UUID.randomUUID();
        ChannelCredentials credentials = (id, channel) -> id.equals(businessId) ? "123:" + channel : null;
        try (TestHttpServer server = new TestHttpServer()) {
            var sender = new TelegramSender(new ChannelHttpClient(Duration.ofSeconds(5)), credentials, server.url());

            sender.send(new OutboundNotification(businessId, Channel.TELEGRAM, "-100123", null, "Hi \"Ana\""));

            TestHttpServer.Request request = server.requests().getFirst();
            assertThat(request.path()).isEqualTo("/bot123:TELEGRAM/sendMessage");
            assertThat(JsonPath.<String>read(request.body(), "$.chat_id")).isEqualTo("-100123");
            assertThat(JsonPath.<String>read(request.body(), "$.text")).isEqualTo("Hi \"Ana\"");
        }
    }
}
