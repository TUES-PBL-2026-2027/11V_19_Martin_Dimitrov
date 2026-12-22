package com.notiflow.notifications.domain;

public enum NotificationStatus {
    PENDING,
    SENDING,
    RETRYING,
    SENT,
    FAILED;

    boolean canBecome(NotificationStatus next) {
        return switch (this) {
            case PENDING, RETRYING -> next == SENDING;
            case SENDING -> next == SENT || next == RETRYING || next == FAILED;
            case SENT, FAILED -> false;
        };
    }
}
