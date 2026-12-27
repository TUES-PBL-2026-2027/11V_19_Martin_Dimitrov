package com.notiflow.support;

import com.notiflow.delivery.adapters.channels.GmailServer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;

/** A local SMTP server that can answer with chosen errors. */
@TestConfiguration(proxyBeanMethods = false)
public class Mailpit {

    private static final int SMTP_PORT = 1025;
    private static final int HTTP_PORT = 8025;

    @Bean
    GenericContainer<?> mailpitContainer() {
        return new GenericContainer<>("axllent/mailpit:v1.35.1")
                .withEnv("MP_ENABLE_CHAOS", "true")
                .withEnv("MP_SMTP_AUTH_ACCEPT_ANY", "true")
                .withEnv("MP_SMTP_AUTH_ALLOW_INSECURE", "true")
                .withExposedPorts(SMTP_PORT, HTTP_PORT)
                .waitingFor(Wait.forHttp("/readyz").forPort(HTTP_PORT));
    }

    @Bean
    DynamicPropertyRegistrar mailProperties(GenericContainer<?> mailpitContainer) {
        return properties -> {
            properties.add("MAIL_HOST", mailpitContainer::getHost);
            properties.add("MAIL_PORT", () -> mailpitContainer.getMappedPort(SMTP_PORT));
            properties.add("MAIL_TLS", () -> false);
        };
    }

    /** No test can reach the real Gmail. */
    @Bean
    @Primary
    GmailServer testGmailServer(GenericContainer<?> mailpitContainer) {
        return new GmailServer(mailpitContainer.getHost(), mailpitContainer.getMappedPort(SMTP_PORT), false);
    }

    @Bean
    Client mailpit(GenericContainer<?> mailpitContainer) {
        return new Client(RestClient.create("http://%s:%d/api/v1".formatted(
                mailpitContainer.getHost(), mailpitContainer.getMappedPort(HTTP_PORT))));
    }

    public record Client(RestClient http) {

        /** Returns the messages to a recipient as JSON. */
        public String search(String recipient) {
            return http.get().uri("/search?query={query}", "to:" + recipient).retrieve().body(String.class);
        }


        public void rejectRecipients(int smtpCode) {
            setChaos("{\"Recipient\": {\"ErrorCode\": %d, \"Probability\": 100}}".formatted(smtpCode));
        }

        public void rejectLogins(int smtpCode) {
            setChaos("{\"Authentication\": {\"ErrorCode\": %d, \"Probability\": 100}}".formatted(smtpCode));
        }

        public void acceptEverything() {
            setChaos("{}");
        }

        private void setChaos(String triggers) {
            http.put().uri("/chaos").contentType(MediaType.APPLICATION_JSON).body(triggers).retrieve().toBodilessEntity();
        }
    }
}
