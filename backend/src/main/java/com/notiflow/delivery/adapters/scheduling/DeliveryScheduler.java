package com.notiflow.delivery.adapters.scheduling;

import com.notiflow.delivery.application.DeliveryWorker;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

import java.time.Duration;

@Configuration
@EnableScheduling
@ConditionalOnBooleanProperty("notiflow.delivery.enabled")
class DeliveryScheduler implements SchedulingConfigurer {

    private final DeliveryWorker worker;
    private final int workers;
    private final Duration pollInterval;

    DeliveryScheduler(DeliveryWorker worker, @Value("${notiflow.delivery.workers}") int workers,
                      @Value("${notiflow.delivery.poll-interval}") Duration pollInterval) {
        this.worker = worker;
        this.workers = workers;
        this.pollInterval = pollInterval;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar tasks) {
        for (int i = 0; i < workers; i++) {
            tasks.addFixedDelayTask(worker::run, pollInterval);
        }
    }
}
