package com.notiflow.delivery.application.port;

import com.notiflow.delivery.domain.DeliveryResult;

/** The message is stored and shown to the business, so it must not contain secrets. */
public class DeliveryException extends RuntimeException {

    private final transient DeliveryResult result;

    private DeliveryException(DeliveryResult result) {
        super(result.error());
        this.result = result;
    }

    public static DeliveryException temporary(String error) {
        return new DeliveryException(DeliveryResult.temporaryFailure(error));
    }

    public static DeliveryException permanent(String error) {
        return new DeliveryException(DeliveryResult.permanentFailure(error));
    }

    public DeliveryResult result() {
        return result;
    }
}
