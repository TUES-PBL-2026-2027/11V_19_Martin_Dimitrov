package com.notiflow.notifications.adapters.web;

import com.notiflow.notifications.application.Inbox;
import com.notiflow.shared.web.ErrorResponses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@Tag(name = "Inbox")
@RequestMapping("/api/v1/inbox")
class InboxController {

    private final Inbox inbox;

    InboxController(Inbox inbox) {
        this.inbox = inbox;
    }

    @Operation(summary = "List the in-app messages of a recipient, newest first")
    @ErrorResponses({400, 401})
    @GetMapping
    List<InboxMessageResponse> list(@AuthenticationPrincipal UUID businessId, @RequestParam String recipient,
                                    @RequestParam(defaultValue = "0") @Min(0) @Max(100_000) int page,
                                    @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return inbox.list(businessId, recipient, page, size).stream().map(InboxMessageResponse::from).toList();
    }

    @Operation(summary = "Mark an in-app message as read")
    @ErrorResponses({400, 401, 403, 404})
    @PostMapping("/{id}/read")
    InboxMessageResponse markRead(@AuthenticationPrincipal UUID businessId, @PathVariable UUID id) {
        return InboxMessageResponse.from(inbox.markRead(businessId, id));
    }
}
