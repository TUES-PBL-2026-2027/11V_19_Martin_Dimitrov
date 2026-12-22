package com.notiflow.delivery.application;

import com.notiflow.delivery.application.port.DeliveryJobRepository;
import com.notiflow.delivery.domain.DeliveryJob;
import com.notiflow.notifications.domain.event.NotificationQueued;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
class QueueDelivery {

    private final DeliveryJobRepository jobs;

    QueueDelivery(DeliveryJobRepository jobs) {
        this.jobs = jobs;
    }

    // Runs in the transaction of the sender, so a notification never exists without its job.
    @EventListener
    void on(NotificationQueued event) {
        jobs.save(DeliveryJob.queue(event.notificationId(), event.queuedAt()));
    }
}
