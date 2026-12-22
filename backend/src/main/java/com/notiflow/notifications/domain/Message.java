package com.notiflow.notifications.domain;

public record Message(String subject, String body) {

    public Message wrap(String prefix, String suffix) {
        return new Message(subject, prefix + body + suffix);
    }
}
