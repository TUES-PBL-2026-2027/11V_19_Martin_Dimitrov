package com.notiflow.delivery.adapters.channels;

import com.notiflow.delivery.application.port.DeliveryException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** The URLs contain secrets, so they must not appear in errors or logs. */
@Component
class ChannelHttpClient {

    private static final int MAX_ERROR_BYTES = 300;

    private final RestClient http;

    ChannelHttpClient(@Value("${notiflow.delivery.http-timeout}") Duration timeout) {
        var requestFactory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(timeout).build());
        requestFactory.setReadTimeout(timeout);
        http = RestClient.builder().requestFactory(requestFactory).build();
    }

    void postJson(URI url, Object body) {
        try {
            http.post().uri(url).contentType(MediaType.APPLICATION_JSON).body(body).retrieve()
                    .onStatus(status -> !status.is2xxSuccessful(), ChannelHttpClient::fail)
                    .toBodilessEntity();
        } catch (ResourceAccessException e) {
            throw DeliveryException.temporary("The channel is not available");
        }
    }

    private static void fail(HttpRequest request, ClientHttpResponse response) throws IOException {
        int status = response.getStatusCode().value();
        String details = new String(response.getBody().readNBytes(MAX_ERROR_BYTES), StandardCharsets.UTF_8);
        String error = "HTTP " + status + " " + details;
        boolean isTemporary = status == HttpStatus.TOO_MANY_REQUESTS.value() || response.getStatusCode().is5xxServerError();
        throw isTemporary ? DeliveryException.temporary(error) : DeliveryException.permanent(error);
    }
}
