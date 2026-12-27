package com.notiflow.notifications.domain;

import com.notiflow.shared.Channel;
import com.notiflow.shared.InvalidRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.notiflow.notifications.domain.NotificationStatus.FAILED;
import static com.notiflow.notifications.domain.NotificationStatus.PENDING;
import static com.notiflow.notifications.domain.NotificationStatus.RETRYING;
import static com.notiflow.notifications.domain.NotificationStatus.SENDING;
import static com.notiflow.notifications.domain.NotificationStatus.SENT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NotificationTest {

    static final Instant LATER = Instant.EPOCH.plusSeconds(5);
    static final Map<NotificationStatus, Set<NotificationStatus>> ALLOWED = Map.of(
            PENDING, EnumSet.of(SENDING),
            SENDING, EnumSet.of(SENT, RETRYING, FAILED),
            RETRYING, EnumSet.of(SENDING),
            SENT, Set.of(),
            FAILED, Set.of());

    @Test
    void startsPending() {
        NotificationRequest request =
                new NotificationRequest(UUID.randomUUID(), UUID.randomUUID(), "key", "hash", Instant.EPOCH);

        Notification notification = Notification.create(request, null, target(), new Message(null, "Hi"));

        assertThat(notification.status()).isEqualTo(PENDING);
        assertThat(notification.requestId()).isEqualTo(request.id());
        assertThat(notification.businessId()).isEqualTo(request.businessId());
    }

    @ParameterizedTest
    @EnumSource
    void allowsOnlyTheDefinedTransitions(NotificationStatus current) {
        for (NotificationStatus next : EnumSet.complementOf(EnumSet.of(PENDING))) {
            if (ALLOWED.get(current).contains(next)) {
                Notification moved = move(notification(current), next);
                assertThat(moved.status()).isEqualTo(next);
                assertThat(moved.updatedAt()).isEqualTo(LATER);
            } else {
                assertThatThrownBy(() -> move(notification(current), next))
                        .isInstanceOf(IllegalStateException.class);
            }
        }
    }

    @ParameterizedTest
    @CsvSource({"TELEGRAM, 123456, 4096", "DISCORD,, 2000"})
    void limitsTheLengthOfChatMessages(Channel channel, String recipient, int max) {
        Target target = new Target(channel, recipient);
        NotificationRequest request =
                new NotificationRequest(UUID.randomUUID(), UUID.randomUUID(), "key", "hash", Instant.EPOCH);

        assertThat(Notification.create(request, null, target, new Message(null, "😀".repeat(max)))).isNotNull();
        assertThatThrownBy(() -> Notification.create(request, null, target, new Message(null, "a".repeat(max + 1))))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining(String.valueOf(max));
    }

    private static Notification move(Notification notification, NotificationStatus next) {
        return switch (next) {
            case SENDING -> notification.startSending(LATER);
            case SENT -> notification.markSent(LATER);
            case RETRYING -> notification.markRetrying(LATER);
            case FAILED -> notification.markFailed(LATER);
            case PENDING -> throw new IllegalArgumentException();
        };
    }

    private static Notification notification(NotificationStatus status) {
        return new Notification(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), null, target(),
                new Message(null, "Hi"), status, Instant.EPOCH, Instant.EPOCH);
    }

    private static Target target() {
        return new Target(Channel.DISCORD, null);
    }
}
