package com.notiflow.identity.adapters.web;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("notiflow.login-attempts")
record LoginLimits(long perEmail, long perIp, Duration period) {
}
