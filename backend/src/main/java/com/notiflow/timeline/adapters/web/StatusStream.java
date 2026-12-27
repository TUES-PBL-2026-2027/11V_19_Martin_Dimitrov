package com.notiflow.timeline.adapters.web;

import com.notiflow.notifications.domain.event.NotificationStatusChanged;
import com.notiflow.shared.web.ErrorResponses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@RestController
@Tag(name = "Timeline")
class StatusStream {

    // Browsers reconnect on their own, and every new connection checks the session again.
    private static final Duration MAX_CONNECTION_TIME = Duration.ofMinutes(5);

    private final Map<UUID, Set<SseEmitter>> connections = new ConcurrentHashMap<>();
    // One thread keeps the order of events, and a slow browser cannot block a delivery worker.
    private final ExecutorService sender = Executors.newSingleThreadExecutor(Thread.ofVirtual().factory());

    @Operation(summary = "Stream status changes as server-sent events named status")
    @ErrorResponses(401)
    @ApiResponse(responseCode = "200", content = @Content(mediaType = MediaType.TEXT_EVENT_STREAM_VALUE,
            schema = @Schema(implementation = NotificationStatusChanged.class)))
    @GetMapping(path = "/api/v1/timeline/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    SseEmitter connect(@AuthenticationPrincipal UUID businessId) throws IOException {
        SseEmitter connection = new SseEmitter(MAX_CONNECTION_TIME.toMillis());
        Set<SseEmitter> ofBusiness = connections.computeIfAbsent(businessId, id -> ConcurrentHashMap.newKeySet());
        connection.onCompletion(() -> ofBusiness.remove(connection));
        connection.onTimeout(connection::complete);
        connection.send(SseEmitter.event().comment("connected"));
        ofBusiness.add(connection);
        return connection;
    }

    @TransactionalEventListener
    void on(NotificationStatusChanged event) {
        sender.execute(() -> connections.getOrDefault(event.businessId(), Set.of())
                .forEach(connection -> send(connection, event)));
    }

    @EventListener(ContextClosedEvent.class)
    void closeConnections() {
        connections.values().stream().flatMap(Collection::stream).forEach(SseEmitter::complete);
        sender.shutdown();
    }

    private static void send(SseEmitter connection, NotificationStatusChanged event) {
        try {
            connection.send(SseEmitter.event().name("status").data(event, MediaType.APPLICATION_JSON));
        } catch (IOException | IllegalStateException e) {
            connection.completeWithError(e);
        }
    }
}
