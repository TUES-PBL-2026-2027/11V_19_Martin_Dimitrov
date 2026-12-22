package com.notiflow.notifications.application;

import com.notiflow.notifications.domain.Message;
import com.notiflow.notifications.domain.Target;
import com.notiflow.shared.Channel;
import com.notiflow.shared.InvalidRequestException;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Without a message the given template is used, or the default one when templateId is null. */
public record SendCommand(List<Target> targets, Message message, UUID templateId, Map<String, String> variables) {

    private static final JsonMapper CANONICAL_JSON =
            JsonMapper.builder().enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS).build();

    public SendCommand {
        if (targets.isEmpty() || targets.stream().map(Target::channel).distinct().count() < targets.size()) {
            throw new InvalidRequestException("Every channel must be given once, and at least one is needed");
        }
        if (message != null && templateId != null) {
            throw new InvalidRequestException("Use either a message or a template");
        }
        if (message != null && message.subject() == null
                && targets.stream().anyMatch(target -> target.channel() == Channel.EMAIL)) {
            throw new InvalidRequestException("An EMAIL message needs a subject");
        }
    }

    String hash() {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(CANONICAL_JSON.writeValueAsBytes(this));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
