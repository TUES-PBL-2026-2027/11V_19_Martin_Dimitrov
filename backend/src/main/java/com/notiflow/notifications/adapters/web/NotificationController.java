package com.notiflow.notifications.adapters.web;

import com.notiflow.notifications.application.NotificationQueries;
import com.notiflow.notifications.application.SendCommand;
import com.notiflow.notifications.application.SendNotifications;
import com.notiflow.notifications.domain.Message;
import com.notiflow.notifications.domain.Notification;
import com.notiflow.notifications.domain.NotificationStatus;
import com.notiflow.notifications.domain.Target;
import com.notiflow.shared.Channel;
import com.notiflow.shared.web.ErrorResponses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@Tag(name = "Notifications")
@RequestMapping("/api/v1/notifications")
class NotificationController {

    private final SendNotifications sendNotifications;
    private final NotificationQueries queries;
    private final SendRateLimiter rateLimiter;

    NotificationController(SendNotifications sendNotifications, NotificationQueries queries,
                           SendRateLimiter rateLimiter) {
        this.sendNotifications = sendNotifications;
        this.queries = queries;
        this.rateLimiter = rateLimiter;
    }

    @Operation(summary = "Send a notification to one or more channels",
            description = "Use either message or templateId. With neither, the default template is used. "
                    + "Telegram allows 4096 and Discord 2000 characters, with prefix and suffix. "
                    + "DISCORD does not use a recipient.")
    @ErrorResponses({400, 401, 403, 409, 429})
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    SendNotifications.Accepted send(@AuthenticationPrincipal UUID businessId,
                                    @Parameter(description = "A new value for each notification, 1 to 255 characters. "
                                            + "A retry with the same value does not send twice.",
                                            example = "order-1001-shipped")
                                    @RequestHeader("Idempotency-Key") String idempotencyKey,
                                    @Valid @RequestBody SendRequest request) {
        rateLimiter.check(businessId);
        return sendNotifications.send(businessId, idempotencyKey, request.toCommand());
    }

    @Operation(summary = "Show a notification and its status")
    @ErrorResponses({400, 401, 404})
    @GetMapping("/{id}")
    NotificationResponse get(@AuthenticationPrincipal UUID businessId, @PathVariable UUID id) {
        return NotificationResponse.from(queries.get(businessId, id));
    }

    record NotificationResponse(UUID id, UUID requestId, Channel channel, String recipient, String subject, String body,
                                NotificationStatus status, Instant createdAt, Instant updatedAt) {

        static NotificationResponse from(Notification notification) {
            return new NotificationResponse(notification.id(), notification.requestId(), notification.channel(),
                    notification.target().recipient(), notification.message().subject(), notification.message().body(),
                    notification.status(), notification.createdAt(), notification.updatedAt());
        }
    }

    @Schema(example = """
            {
              "channels": [{"channel": "EMAIL", "recipient": "customer@example.com"}],
              "message": {"subject": "Your order", "body": "Your order was shipped."}
            }""")
    record SendRequest(
            @NotEmpty List<@NotNull @Valid TargetRequest> channels,
            @Valid MessageRequest message,
            UUID templateId,
            Map<String, String> variables) {

        SendCommand toCommand() {
            return new SendCommand(
                    channels.stream().map(target -> new Target(target.channel(), target.recipient())).toList(),
                    message == null ? null : new Message(message.subject(), message.body()),
                    templateId,
                    variables == null ? Map.of() : variables);
        }
    }

    record TargetRequest(@NotNull Channel channel, String recipient) {
    }

    record MessageRequest(@Size(min = 1, max = 200) String subject, @NotBlank @Size(max = 10_000) String body) {
    }
}
