package com.notiflow.delivery.application;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

@ConfigurationProperties("notiflow.delivery")
public record DeliveryProperties(Duration lease, List<Duration> retryDelays) {
}
