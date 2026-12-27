package com.notiflow.timeline.adapters.web;

import com.notiflow.notifications.application.NotificationHistory.StatusCount;
import com.notiflow.shared.web.ErrorResponses;
import com.notiflow.timeline.application.Timeline;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@Tag(name = "Timeline")
class StatisticsController {

    private final Timeline timeline;

    StatisticsController(Timeline timeline) {
        this.timeline = timeline;
    }

    /** The default period is the last 30 days. */
    @Operation(summary = "Count notifications by channel and status. The default is the last 30 days")
    @ErrorResponses({400, 401})
    @GetMapping("/api/v1/statistics")
    List<StatusCount> statistics(@AuthenticationPrincipal UUID businessId,
                                 @RequestParam(required = false) Instant from,
                                 @RequestParam(required = false) Instant to) {
        return timeline.statistics(businessId, from, to);
    }
}
