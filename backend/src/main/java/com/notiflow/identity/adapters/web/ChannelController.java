package com.notiflow.identity.adapters.web;

import com.notiflow.identity.application.ChannelSettings;
import com.notiflow.identity.domain.ChannelConfig;
import com.notiflow.shared.Channel;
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
@RequestMapping("/api/v1/channels")
class ChannelController {

    private final ChannelSettings settings;

    ChannelController(ChannelSettings settings) {
        this.settings = settings;
    }

    @GetMapping
    List<ChannelResponse> list(@AuthenticationPrincipal UUID businessId) {
        return settings.list(businessId).stream().map(ChannelResponse::from).toList();
    }

    @PutMapping("/{channel}")
    ChannelResponse update(@AuthenticationPrincipal UUID businessId, @PathVariable Channel channel,
                           @Valid @RequestBody ChannelRequest request) {
        return ChannelResponse.from(settings.update(businessId, channel, request.enabled(), request.credential()));
    }

    record ChannelRequest(@NotNull Boolean enabled, @Size(max = 500) String credential) {
    }

    record ChannelResponse(Channel channel, boolean enabled, boolean hasCredential) {

        static ChannelResponse from(ChannelConfig config) {
            return new ChannelResponse(config.channel(), config.enabled(), config.credential() != null);
        }
    }
}
