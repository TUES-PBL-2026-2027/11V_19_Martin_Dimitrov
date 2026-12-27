package com.notiflow.delivery.adapters.channels;

import com.notiflow.delivery.application.port.ChannelSender;
import com.notiflow.delivery.application.port.DeliveryException;
import com.notiflow.identity.application.GmailAccounts;
import com.notiflow.notifications.application.NotificationDelivery.OutboundNotification;
import com.notiflow.shared.Channel;
import org.eclipse.angus.mail.smtp.SMTPAddressFailedException;
import org.eclipse.angus.mail.smtp.SMTPSendFailedException;
import org.eclipse.angus.mail.smtp.SMTPSenderFailedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

@Component
class EmailSender implements ChannelSender {

    private static final Logger log = LoggerFactory.getLogger(EmailSender.class);
    private static final String REJECTED_LOGIN = "Gmail rejected the login. "
            + "Check the Gmail address and the app password in the settings of the EMAIL channel";
    private static final int FIRST_PERMANENT_CODE = 500;

    private final JavaMailSender platformSender;
    private final String platformAddress;
    private final GmailAccounts gmailAccounts;
    private final GmailServer gmailServer;

    EmailSender(JavaMailSender platformSender, @Value("${notiflow.mail-from}") String platformAddress,
                GmailAccounts gmailAccounts, GmailServer gmailServer) {
        this.platformSender = platformSender;
        this.platformAddress = platformAddress;
        this.gmailAccounts = gmailAccounts;
        this.gmailServer = gmailServer;
    }

    @Override
    public Channel channel() {
        return Channel.EMAIL;
    }

    @Override
    public void send(OutboundNotification notification) {
        Optional<GmailAccounts.Account> gmail = gmailAccounts.gmailAccount(notification.businessId());
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(gmail.map(GmailAccounts.Account::address).orElse(platformAddress));
        mail.setTo(notification.recipient());
        mail.setSubject(notification.subject().replaceAll("\\R", " "));
        mail.setText(notification.body());
        try {
            gmail.map(gmailServer::senderFor).orElse(platformSender).send(mail);
        } catch (MailException e) {
            log.warn("Email was not sent", e);
            throw gmail.isPresent() && isRejectedLogin(e)
                    ? DeliveryException.permanent(REJECTED_LOGIN) : toDeliveryException(e);
        }
    }

    // The message is the answer of the server. A 4xx code means that Gmail wants us to try again later.
    private static boolean isRejectedLogin(MailException e) {
        return e instanceof MailAuthenticationException && !e.getCause().getMessage().startsWith("4");
    }

    private static DeliveryException toDeliveryException(MailException e) {
        int code = e instanceof MailSendException sendException ? smtpCode(sendException) : 0;
        if (code >= FIRST_PERMANENT_CODE) {
            return DeliveryException.permanent("The email server rejected the message: SMTP " + code);
        }
        return DeliveryException.temporary(code == 0
                ? "The email server is not available" : "The email server answered with SMTP " + code);
    }

    private static int smtpCode(MailSendException e) {
        return Stream.of(e.getMessageExceptions())
                .flatMap(failure -> Stream.<Throwable>iterate(failure, Objects::nonNull, Throwable::getCause))
                .mapToInt(EmailSender::smtpCode)
                .max().orElse(0);
    }

    private static int smtpCode(Throwable failure) {
        return switch (failure) {
            case SMTPAddressFailedException address -> address.getReturnCode();
            case SMTPSenderFailedException sender -> sender.getReturnCode();
            case SMTPSendFailedException send -> send.getReturnCode();
            default -> 0;
        };
    }
}
