package com.notiflow.timeline.adapters.web;

import com.notiflow.notifications.application.NotificationHistory.StatusCount;
import com.notiflow.timeline.application.Timeline;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
class StatisticsController {

    private final Timeline timeline;

    StatisticsController(Timeline timeline) {
        this.timeline = timeline;
    }

    /** The default period is the last 30 days. */
    @GetMapping("/api/v1/statistics")
    List<StatusCount> statistics(@AuthenticationPrincipal UUID businessId,
                                 @RequestParam(required = false) Instant from,
                                 @RequestParam(required = false) Instant to) {
        return timeline.statistics(businessId, from, to);
    }
}
