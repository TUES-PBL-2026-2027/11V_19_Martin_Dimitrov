package com.notiflow.delivery.application.port;

import com.notiflow.delivery.domain.DeliveryJob;

public interface DeliveryJobRepository {

    void save(DeliveryJob job);
}
