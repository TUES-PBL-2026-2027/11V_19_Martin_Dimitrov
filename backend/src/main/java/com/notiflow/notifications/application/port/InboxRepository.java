package com.notiflow.notifications.application.port;

import com.notiflow.notifications.domain.InboxMessage;

public interface InboxRepository {

    void save(InboxMessage message);
}
