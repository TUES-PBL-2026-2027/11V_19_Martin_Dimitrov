package com.notiflow.delivery.application;

import com.notiflow.delivery.application.DeliveryQueue.ClaimedJob;
import com.notiflow.delivery.application.port.ChannelSender;
import com.notiflow.delivery.application.port.DeliveryException;
import com.notiflow.delivery.domain.DeliveryResult;
import com.notiflow.notifications.application.NotificationDelivery.OutboundNotification;
import com.notiflow.shared.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class DeliveryWorker {

    private static final Logger log = LoggerFactory.getLogger(DeliveryWorker.class);

    private final DeliveryQueue queue;
    private final Map<Channel, ChannelSender> senders;

    DeliveryWorker(DeliveryQueue queue, List<ChannelSender> senders) {
        this.queue = queue;
        this.senders = senders.stream().collect(Collectors.toMap(ChannelSender::channel, Function.identity()));
    }

    /** Works until no job is due. */
    public void run() {
        boolean foundWork;
        do {
            foundWork = queue.releaseNextExpired() || deliverNext();
        } while (foundWork);
    }

    // Not transactional: a slow channel must not hold a database connection or a row lock.
    private boolean deliverNext() {
        Optional<ClaimedJob> claimed = queue.claimNext();
        claimed.ifPresent(job -> queue.finish(job, send(job.notification())));
        return claimed.isPresent();
    }

    private DeliveryResult send(OutboundNotification notification) {
        try {
            senders.get(notification.channel()).send(notification);
            return DeliveryResult.sent();
        } catch (DeliveryException e) {
            return e.result();
        } catch (RuntimeException e) {
            log.error("Unexpected error while sending over {}", notification.channel(), e);
            return DeliveryResult.temporaryFailure("Unexpected error");
        }
    }
}
