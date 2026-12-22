package com.notiflow.notifications.adapters.web;

import com.notiflow.notifications.application.Inbox;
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
@RequestMapping("/api/v1/inbox")
class InboxController {

    private final Inbox inbox;

    InboxController(Inbox inbox) {
        this.inbox = inbox;
    }

    @GetMapping
    List<InboxMessageResponse> list(@AuthenticationPrincipal UUID businessId, @RequestParam String recipient,
                                    @RequestParam(defaultValue = "0") @Min(0) @Max(100_000) int page,
                                    @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return inbox.list(businessId, recipient, page, size).stream().map(InboxMessageResponse::from).toList();
    }

    @PostMapping("/{id}/read")
    InboxMessageResponse markRead(@AuthenticationPrincipal UUID businessId, @PathVariable UUID id) {
        return InboxMessageResponse.from(inbox.markRead(businessId, id));
    }
}
