package com.notiflow.delivery.application.port;

import com.notiflow.delivery.domain.DeliveryAttempt;

import java.util.List;
import java.util.UUID;

public interface DeliveryAttemptRepository {

    void save(DeliveryAttempt attempt);

    List<DeliveryAttempt> findByNotification(UUID notificationId);
}
