package com.notiflow.shared;

public enum Channel {
    EMAIL,
    TELEGRAM,
    DISCORD,
    IN_APP;

    public boolean hasSubject() {
        return this == EMAIL || this == IN_APP;
    }
}
