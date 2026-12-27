package com.notiflow.delivery.adapters.channels;

import com.jayway.jsonpath.JsonPath;
import com.notiflow.delivery.application.port.DeliveryException;
import com.notiflow.delivery.domain.DeliveryResult.Outcome;
import com.notiflow.notifications.application.NotificationDelivery.OutboundNotification;
import com.notiflow.shared.Channel;
import com.notiflow.support.IntegrationTest;
import com.notiflow.support.Mailpit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

@IntegrationTest
class EmailSenderIntegrationTest {

    @Autowired
    EmailSender sender;
    @Autowired
    GmailServer gmailServer;
    @Autowired
    Mailpit.Client mailpit;

    final String recipient = UUID.randomUUID() + "@example.com";

    @AfterEach
    void acceptEverything() {
        mailpit.acceptEverything();
    }

    @Test
    void sendsThePlainTextMessage() {
        sender.send(email("Здравей\r\nBcc: other@example.com", "Hi Ана"));

        String found = mailpit.search(recipient);
        assertThat(JsonPath.<Integer>read(found, "$.messages_count")).isEqualTo(1);
        assertThat(JsonPath.<String>read(found, "$.messages[0].Subject")).isEqualTo("Здравей Bcc: other@example.com");
        assertThat(JsonPath.<String>read(found, "$.messages[0].Snippet")).isEqualTo("Hi Ана");
        assertThat(JsonPath.<List<Object>>read(found, "$.messages[0].Bcc")).isNullOrEmpty();
        assertThat(JsonPath.<String>read(found, "$.messages[0].From.Address")).isEqualTo("notiflow@example.com");
    }

    @ParameterizedTest
    @CsvSource({"550, PERMANENT_FAILURE", "451, TEMPORARY_FAILURE"})
    void theSmtpCodeDecidesIfTheErrorIsPermanent(int code, Outcome outcome) {
        mailpit.rejectRecipients(code);

        DeliveryException e = catchThrowableOfType(DeliveryException.class, () -> sender.send(email("Hello", "Hi")));

        assertThat(e.result().outcome()).isEqualTo(outcome);
        assertThat(e).hasMessageContaining("SMTP " + code);
    }

    @Test
    void anUnreachableServerIsATemporaryError() {
        JavaMailSenderImpl unreachable = new JavaMailSenderImpl();
        unreachable.setHost("localhost");
        unreachable.setPort(1);

        DeliveryException e = catchThrowableOfType(DeliveryException.class,
                () -> new EmailSender(unreachable, "notiflow@example.com", businessId -> Optional.empty(), gmailServer)
                        .send(email("Hello", "Hi")));

        assertThat(e.result().outcome()).isEqualTo(Outcome.TEMPORARY_FAILURE);
        assertThat(e).hasMessage("The email server is not available");
    }

    private OutboundNotification email(String subject, String body) {
        return new OutboundNotification(UUID.randomUUID(), Channel.EMAIL, recipient, subject, body);
    }
}
