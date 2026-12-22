package com.notiflow.notifications.adapters.web;

import com.notiflow.notifications.application.SendCommand;
import com.notiflow.notifications.application.SendNotifications;
import com.notiflow.notifications.domain.Message;
import com.notiflow.notifications.domain.Target;
import com.notiflow.shared.Channel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
class NotificationController {

    private final SendNotifications sendNotifications;

    NotificationController(SendNotifications sendNotifications) {
        this.sendNotifications = sendNotifications;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    SendNotifications.Accepted send(@AuthenticationPrincipal UUID businessId,
                                    @RequestHeader("Idempotency-Key") String idempotencyKey,
                                    @Valid @RequestBody SendRequest request) {
        return sendNotifications.send(businessId, idempotencyKey, request.toCommand());
    }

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
