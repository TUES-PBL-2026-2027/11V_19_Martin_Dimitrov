package com.notiflow.delivery.application.port;

import com.notiflow.delivery.domain.DeliveryAttempt;

public interface DeliveryAttemptRepository {

    void save(DeliveryAttempt attempt);
}
