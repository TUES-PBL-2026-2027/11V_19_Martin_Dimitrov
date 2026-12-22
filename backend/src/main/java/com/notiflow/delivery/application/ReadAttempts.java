package com.notiflow.delivery.application;

import com.notiflow.delivery.application.port.DeliveryAttemptRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
class ReadAttempts implements DeliveryHistory {

    private final DeliveryAttemptRepository attempts;

    ReadAttempts(DeliveryAttemptRepository attempts) {
        this.attempts = attempts;
    }

    @Override
    public List<Attempt> attempts(UUID notificationId) {
        return attempts.findByNotification(notificationId).stream()
                .map(attempt -> new Attempt(attempt.attemptNumber(), attempt.result().outcome().name(),
                        attempt.result().error(), attempt.attemptedAt()))
                .toList();
    }
}
