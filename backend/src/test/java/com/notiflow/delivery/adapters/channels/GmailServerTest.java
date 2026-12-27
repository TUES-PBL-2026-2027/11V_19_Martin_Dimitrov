package com.notiflow.delivery.adapters.channels;

import com.notiflow.identity.application.GmailAccounts;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import static org.assertj.core.api.Assertions.assertThat;

class GmailServerTest {

    @Test
    void sendsThePasswordOnlyToGmailOverStartTls() {
        var account = new GmailAccounts.Account("shop@gmail.com", "abcdefghijklmnop");

        var sender = (JavaMailSenderImpl) new GmailServerConfig().gmailServer().senderFor(account);

        assertThat(sender.getHost()).isEqualTo("smtp.gmail.com");
        assertThat(sender.getPort()).isEqualTo(587);
        assertThat(sender.getUsername()).isEqualTo("shop@gmail.com");
        assertThat(sender.getPassword()).isEqualTo("abcdefghijklmnop");
        assertThat(sender.getJavaMailProperties()).containsEntry("mail.smtp.starttls.required", "true");
        assertThat(account.toString()).doesNotContain("abcdefghijklmnop");
    }
}
