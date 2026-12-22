package com.notiflow.delivery.application;

import com.notiflow.delivery.application.DeliveryQueue.ClaimedJob;
import com.notiflow.delivery.application.port.ChannelSender;
import com.notiflow.delivery.application.port.DeliveryException;
import com.notiflow.delivery.domain.DeliveryResult;
import com.notiflow.notifications.application.NotificationDelivery.OutboundNotification;
import com.notiflow.shared.Channel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DeliveryWorkerTest {

    static final OutboundNotification EMAIL =
            new OutboundNotification(UUID.randomUUID(), Channel.EMAIL, "ana@example.com", "Hello", "Hi");
    static final ClaimedJob JOB = new ClaimedJob(UUID.randomUUID(), UUID.randomUUID(), EMAIL);

    final DeliveryQueue queue = mock();
    final ChannelSender emailSender = mock();
    DeliveryWorker worker;

    @BeforeEach
    void createWorker() {
        when(emailSender.channel()).thenReturn(Channel.EMAIL);
        when(queue.claimNext()).thenReturn(Optional.of(JOB), Optional.empty());
        worker = new DeliveryWorker(queue, List.of(emailSender));
    }

    @Test
    void sendsThroughTheChannelOfTheNotification() {
        worker.run();

        verify(emailSender).send(EMAIL);
        verify(queue).finish(JOB, DeliveryResult.sent());
    }

    @Test
    void reportsTheFailureOfTheChannel() {
        doThrow(DeliveryException.permanent("HTTP 400")).when(emailSender).send(EMAIL);

        worker.run();

        verify(queue).finish(JOB, DeliveryResult.permanentFailure("HTTP 400"));
    }

    @Test
    void anUnexpectedErrorIsTemporaryAndKeepsItsDetailsPrivate() {
        doThrow(new IllegalStateException("secret")).when(emailSender).send(EMAIL);

        worker.run();

        verify(queue).finish(JOB, DeliveryResult.temporaryFailure("Unexpected error"));
    }

    @Test
    void releasesEveryExpiredLease() {
        when(queue.releaseNextExpired()).thenReturn(true, true, false);

        worker.run();

        verify(queue, times(4)).releaseNextExpired();
        verify(queue, times(2)).claimNext();
    }
}
