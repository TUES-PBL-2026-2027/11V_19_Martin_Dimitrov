package com.notiflow.notifications.domain;

import com.notiflow.shared.Channel;
import com.notiflow.shared.InvalidRequestException;

import java.util.regex.Pattern;

public record Target(Channel channel, String recipient) {

    private static final Pattern EMAIL = Pattern.compile("(?=.{1,254}$)[^\\s@,;:<>()\"]+@[^\\s@,;:<>()\"]+\\.[^\\s@,;:<>()\"]+");
    private static final Pattern TELEGRAM_CHAT = Pattern.compile("-?\\d{1,20}|@[A-Za-z0-9_]{5,32}");
    private static final int MAX_IN_APP_LENGTH = 255;

    public Target {
        if (!isValid(channel, recipient)) {
            throw new InvalidRequestException(channel == Channel.DISCORD
                    ? "DISCORD has no recipient" : "Missing or invalid recipient for " + channel);
        }
    }

    private static boolean isValid(Channel channel, String recipient) {
        if (channel == Channel.DISCORD || recipient == null) {
            return channel == Channel.DISCORD && recipient == null;
        }
        return switch (channel) {
            case EMAIL -> EMAIL.matcher(recipient).matches();
            case TELEGRAM -> TELEGRAM_CHAT.matcher(recipient).matches();
            default -> !recipient.isBlank() && recipient.length() <= MAX_IN_APP_LENGTH;
        };
    }
}
