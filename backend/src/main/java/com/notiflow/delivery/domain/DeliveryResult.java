package com.notiflow.delivery.domain;

public record DeliveryResult(Outcome outcome, String error) {

    public enum Outcome {
        SENT,
        TEMPORARY_FAILURE,
        PERMANENT_FAILURE,
        LEASE_EXPIRED
    }

    public static DeliveryResult sent() {
        return new DeliveryResult(Outcome.SENT, null);
    }

    public static DeliveryResult temporaryFailure(String error) {
        return new DeliveryResult(Outcome.TEMPORARY_FAILURE, error);
    }

    public static DeliveryResult permanentFailure(String error) {
        return new DeliveryResult(Outcome.PERMANENT_FAILURE, error);
    }

    public static DeliveryResult leaseExpired() {
        return new DeliveryResult(Outcome.LEASE_EXPIRED, "The worker did not finish in time");
    }
}
