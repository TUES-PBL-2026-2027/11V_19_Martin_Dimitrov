package com.notiflow.notifications.adapters.web;

import com.notiflow.notifications.application.Inbox;
import com.notiflow.notifications.domain.Target;
import com.notiflow.shared.Channel;
import com.notiflow.shared.web.ErrorResponses;
import com.notiflow.shared.web.OpenApiConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@Tag(name = "Widget")
@RequestMapping("/api/v1")
class WidgetController {

    private static final String ORIGIN_NOTE =
            "The Origin header must be one of the allowed origins of the business.";

    private final WidgetTokens tokens;
    private final Inbox inbox;

    WidgetController(WidgetTokens tokens, Inbox inbox) {
        this.tokens = tokens;
        this.inbox = inbox;
    }

    /** Called by the backend of the business, which knows who the recipient is. */
    @Operation(summary = "Create a widget token for one recipient")
    @ErrorResponses({400, 401, 403})
    @PostMapping("/widget-tokens")
    @ResponseStatus(HttpStatus.CREATED)
    TokenResponse issueToken(@AuthenticationPrincipal UUID businessId, @Valid @RequestBody TokenRequest request) {
        Target inboxOwner = new Target(Channel.IN_APP, request.recipient());
        Jwt token = tokens.issue(businessId, inboxOwner.recipient());
        return new TokenResponse(token.getTokenValue(), token.getExpiresAt());
    }

    @Operation(summary = "List the messages of the token owner, newest first", description = ORIGIN_NOTE)
    @ErrorResponses({400, 401, 403})
    @SecurityRequirement(name = OpenApiConfig.WIDGET_TOKEN)
    @GetMapping("/widget/inbox")
    List<InboxMessageResponse> list(@AuthenticationPrincipal Jwt token,
                                    @RequestParam(defaultValue = "0") @Min(0) @Max(100_000) int page,
                                    @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return inbox.list(WidgetTokens.businessId(token), token.getSubject(), page, size).stream()
                .map(InboxMessageResponse::from)
                .toList();
    }

    @Operation(summary = "Mark a message of the token owner as read", description = ORIGIN_NOTE)
    @ErrorResponses({400, 401, 403, 404})
    @SecurityRequirement(name = OpenApiConfig.WIDGET_TOKEN)
    @PostMapping("/widget/inbox/{id}/read")
    InboxMessageResponse markRead(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
        return InboxMessageResponse.from(
                inbox.markReadBy(token.getSubject(), WidgetTokens.businessId(token), id));
    }

    record TokenRequest(@NotBlank @Schema(example = "customer-42") String recipient) {
    }

    record TokenResponse(
            @Schema(example = "FAKE.WIDGET.TOKEN", description = "The example is a fake value") String token,
            Instant expiresAt) {
    }
}
