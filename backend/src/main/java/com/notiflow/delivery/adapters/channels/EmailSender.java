package com.notiflow.delivery.adapters.channels;

import com.notiflow.delivery.application.port.ChannelSender;
import com.notiflow.delivery.application.port.DeliveryException;
import com.notiflow.notifications.application.NotificationDelivery.OutboundNotification;
import com.notiflow.shared.Channel;
import org.eclipse.angus.mail.smtp.SMTPAddressFailedException;
import org.eclipse.angus.mail.smtp.SMTPSendFailedException;
import org.eclipse.angus.mail.smtp.SMTPSenderFailedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.stream.Stream;

@Component
class EmailSender implements ChannelSender {

    private static final Logger log = LoggerFactory.getLogger(EmailSender.class);
    private static final int FIRST_PERMANENT_CODE = 500;

    private final JavaMailSender mailSender;
    private final String from;

    EmailSender(JavaMailSender mailSender, @Value("${notiflow.mail-from}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    @Override
    public Channel channel() {
        return Channel.EMAIL;
    }

    @Override
    public void send(OutboundNotification notification) {
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(from);
        mail.setTo(notification.recipient());
        mail.setSubject(notification.subject().replaceAll("\\R", " "));
        mail.setText(notification.body());
        try {
            mailSender.send(mail);
        } catch (MailException e) {
            log.warn("Email was not sent", e);
            throw toDeliveryException(e);
        }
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
