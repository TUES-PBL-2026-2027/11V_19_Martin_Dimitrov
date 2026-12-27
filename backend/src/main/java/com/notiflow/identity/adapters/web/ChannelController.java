package com.notiflow.identity.adapters.web;

import com.notiflow.identity.application.ChannelSettings;
import com.notiflow.identity.domain.ChannelConfig;
import com.notiflow.shared.Channel;
import com.notiflow.shared.web.ErrorResponses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@Tag(name = "Channels")
@RequestMapping("/api/v1/channels")
class ChannelController {

    private final ChannelSettings settings;

    ChannelController(ChannelSettings settings) {
        this.settings = settings;
    }

    @Operation(summary = "List the channels and their settings")
    @ErrorResponses(401)
    @GetMapping
    List<ChannelResponse> list(@AuthenticationPrincipal UUID businessId) {
        return settings.list(businessId).stream().map(ChannelResponse::from).toList();
    }

    @Operation(summary = "Turn a channel on or off and set its credential",
            description = "The credential is a Telegram bot token or a Discord webhook URL. "
                    + "EMAIL and IN_APP do not use one. Without it, the saved credential is kept.")
    @ErrorResponses({400, 401, 403})
    @PutMapping("/{channel}")
    ChannelResponse update(@AuthenticationPrincipal UUID businessId, @PathVariable Channel channel,
                           @Valid @RequestBody ChannelRequest request) {
        return ChannelResponse.from(settings.update(businessId, channel, request.enabled(), request.credential()));
    }

    record ChannelRequest(
            @NotNull Boolean enabled,
            @Size(max = 500) @Schema(example = FakeExamples.CREDENTIAL, description = FakeExamples.NOTE)
            String credential) {
    }

    record ChannelResponse(Channel channel, boolean enabled, boolean hasCredential) {

        static ChannelResponse from(ChannelConfig config) {
            return new ChannelResponse(config.channel(), config.enabled(), config.credential() != null);
        }
    }
}
