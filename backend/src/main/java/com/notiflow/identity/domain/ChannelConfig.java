package com.notiflow.identity.domain;

import com.notiflow.shared.Channel;
import com.notiflow.shared.InvalidRequestException;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/** The credential is the Telegram bot token, the Discord webhook URL or the optional Gmail account of EMAIL. */
public record ChannelConfig(UUID id, UUID businessId, Channel channel, boolean enabled, String credential,
                            Instant createdAt) {

    private static final Map<Channel, Pattern> CREDENTIAL_FORMATS = Map.of(
            Channel.TELEGRAM, Pattern.compile("\\d+:[A-Za-z0-9_-]{30,100}"),
            Channel.DISCORD, Pattern.compile(
                    "https://((ptb|canary)\\.)?discord(app)?\\.com/api(/v\\d+)?/webhooks/\\d+/[A-Za-z0-9_-]+"));

    public static ChannelConfig disabled(UUID businessId, Channel channel, Instant now) {
        return new ChannelConfig(UUID.randomUUID(), businessId, channel, false, null, now);
    }

    public ChannelConfig withCredential(String newCredential) {
        Pattern format = CREDENTIAL_FORMATS.get(channel);
        if (format == null) {
            throw new InvalidRequestException(channel + " does not use a credential");
        }
        if (!format.matcher(newCredential).matches()) {
            throw new InvalidRequestException("Invalid credential for " + channel);
        }
        return new ChannelConfig(id, businessId, channel, enabled, newCredential, createdAt);
    }

    public ChannelConfig withGmailAccount(GmailAccount account) {
        if (channel != Channel.EMAIL) {
            throw new InvalidRequestException(channel + " does not use a Gmail account");
        }
        return new ChannelConfig(id, businessId, channel, enabled, account.toCredential(), createdAt);
    }

    public ChannelConfig withoutCredential() {
        return new ChannelConfig(id, businessId, channel, enabled, null, createdAt);
    }

    public Optional<GmailAccount> gmailAccount() {
        return Optional.ofNullable(credential)
                .filter(saved -> channel == Channel.EMAIL)
                .map(GmailAccount::fromCredential);
    }

    public ChannelConfig withEnabled(boolean newEnabled) {
        if (newEnabled && credential == null && CREDENTIAL_FORMATS.containsKey(channel)) {
            throw new InvalidRequestException(channel + " needs a credential before it can be enabled");
        }
        return new ChannelConfig(id, businessId, channel, newEnabled, credential, createdAt);
    }

    @Override
    public String toString() {
        return "ChannelConfig[businessId=%s, channel=%s, enabled=%s]".formatted(businessId, channel, enabled);
    }
}
