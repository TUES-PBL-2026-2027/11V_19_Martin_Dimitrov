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

class DiscordSenderTest {

    @Test
    void postsTheTextToTheWebhookOfTheBusiness() {
        UUID businessId = UUID.randomUUID();
        ChannelCredentials credentials =
                (id, channel) -> id.equals(businessId) ? "https://discord.com/api/webhooks/1/abc" : null;
        try (TestHttpServer server = new TestHttpServer()) {
            server.answer(204, "");
            var sender = new DiscordSender(new ChannelHttpClient(Duration.ofSeconds(5)), credentials, server.url());

            sender.send(new OutboundNotification(businessId, Channel.DISCORD, null, null, "Hi"));

            TestHttpServer.Request request = server.requests().getFirst();
            assertThat(request.path()).isEqualTo("/api/webhooks/1/abc");
            assertThat(JsonPath.<String>read(request.body(), "$.content")).isEqualTo("Hi");
        }
    }
}
