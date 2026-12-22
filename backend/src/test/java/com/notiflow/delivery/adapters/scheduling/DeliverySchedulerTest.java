package com.notiflow.delivery.adapters.scheduling;

import com.notiflow.delivery.application.DeliveryWorker;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.task.TaskSchedulingAutoConfiguration;
import org.springframework.boot.convert.ApplicationConversionService;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

class DeliverySchedulerTest {

    final DeliveryWorker worker = mock();
    final ApplicationContextRunner context = new ApplicationContextRunner()
            .withInitializer(applicationContext -> applicationContext.getBeanFactory()
                    .setConversionService(ApplicationConversionService.getSharedInstance()))
            .withConfiguration(AutoConfigurations.of(TaskSchedulingAutoConfiguration.class))
            .withBean(DeliveryWorker.class, () -> worker)
            .withUserConfiguration(DeliveryScheduler.class)
            .withPropertyValues("notiflow.delivery.workers=2", "notiflow.delivery.poll-interval=20ms");

    @Test
    void runsTheWorkersAgainAndAgain() {
        context.withPropertyValues("notiflow.delivery.enabled=true")
                .run(running -> verify(worker, timeout(5000).atLeast(4)).run());
    }

    @Test
    void canBeTurnedOff() {
        context.withPropertyValues("notiflow.delivery.enabled=false")
                .run(running -> assertThat(running).doesNotHaveBean(DeliveryScheduler.class));
    }
}
