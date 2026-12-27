package com.notiflow.timeline.adapters.web;

import com.notiflow.notifications.application.NotificationHistory;
import com.notiflow.shared.Channel;
import com.notiflow.shared.web.ErrorResponses;
import com.notiflow.timeline.application.Timeline;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@Tag(name = "Timeline")
@RequestMapping("/api/v1/timeline")
class TimelineController {

    private final Timeline timeline;

    TimelineController(Timeline timeline) {
        this.timeline = timeline;
    }

    @Operation(summary = "List sent notifications, newest first")
    @ErrorResponses({400, 401})
    @GetMapping
    List<NotificationHistory.Entry> list(@AuthenticationPrincipal UUID businessId,
                                         @RequestParam(required = false) Channel channel,
                                         @RequestParam(required = false) String status,
                                         @RequestParam(defaultValue = "0") @Min(0) @Max(100_000) int page,
                                         @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return timeline.list(businessId, channel, status, page, size);
    }

    @Operation(summary = "Show a notification with its delivery attempts")
    @ErrorResponses({400, 401, 404})
    @GetMapping("/{notificationId}")
    Timeline.Details details(@AuthenticationPrincipal UUID businessId, @PathVariable UUID notificationId) {
        return timeline.details(businessId, notificationId);
    }
}
