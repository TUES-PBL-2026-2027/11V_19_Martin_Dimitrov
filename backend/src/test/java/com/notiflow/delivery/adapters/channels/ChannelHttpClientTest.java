package com.notiflow.delivery.adapters.channels;

import com.notiflow.delivery.application.port.DeliveryException;
import com.notiflow.delivery.domain.DeliveryResult.Outcome;
import com.notiflow.support.TestHttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.net.URI;
import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class ChannelHttpClientTest {

    final TestHttpServer server = new TestHttpServer();
    final ChannelHttpClient http = new ChannelHttpClient(Duration.ofMillis(500));

    @AfterEach
    void stopServer() {
        server.close();
    }

    @ParameterizedTest
    @CsvSource({
            "429, TEMPORARY_FAILURE",
            "500, TEMPORARY_FAILURE",
            "503, TEMPORARY_FAILURE",
            "302, PERMANENT_FAILURE",
            "400, PERMANENT_FAILURE",
            "401, PERMANENT_FAILURE",
            "404, PERMANENT_FAILURE"})
    void theStatusDecidesIfAnErrorIsPermanent(int status, Outcome outcome) {
        server.answer(status, "details " + "x".repeat(1000));

        DeliveryException e = failedPost();

        assertThat(e.result().outcome()).isEqualTo(outcome);
        assertThat(e.getMessage()).startsWith("HTTP " + status + " details").hasSizeLessThan(400);
        assertSecretIsHidden(e);
    }

    @Test
    void aTimeoutIsTemporary() {
        server.delay(1500);

        DeliveryException e = failedPost();

        assertThat(e.result().outcome()).isEqualTo(Outcome.TEMPORARY_FAILURE);
        assertSecretIsHidden(e);
    }

    @Test
    void anUnreachableServerIsATemporaryError() {
        server.close();

        DeliveryException e = failedPost();

        assertThat(e.result().outcome()).isEqualTo(Outcome.TEMPORARY_FAILURE);
        assertSecretIsHidden(e);
    }

    private DeliveryException failedPost() {
        return catchThrowableOfType(DeliveryException.class,
                () -> http.postJson(URI.create(server.url() + "/secret"), Map.of()));
    }

    private static void assertSecretIsHidden(DeliveryException e) {
        assertThat(e).hasMessageNotContaining("secret").hasNoCause();
    }
}
