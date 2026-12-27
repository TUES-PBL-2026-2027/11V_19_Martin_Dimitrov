package com.notiflow.identity.application;

import com.notiflow.identity.application.port.ChannelConfigRepository;
import com.notiflow.identity.domain.ChannelConfig;
import com.notiflow.identity.domain.GmailAccount;
import com.notiflow.shared.Channel;
import com.notiflow.shared.InvalidRequestException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ChannelSettingsTest {

    static final UUID BUSINESS_ID = UUID.randomUUID();
    static final String TOKEN = "123456:" + "a".repeat(35);

    final ChannelConfigRepository configs = mock();
    final ChannelSettings settings = new ChannelSettings(configs, Clock.systemUTC());

    @Test
    void listsEveryChannelAsDisabledAtFirst() {
        assertThat(settings.list(BUSINESS_ID)).extracting(ChannelConfig::channel).containsExactly(Channel.values());
        assertThat(settings.list(BUSINESS_ID)).noneMatch(ChannelConfig::enabled);
    }

    @Test
    void keepsTheStoredCredentialWhenNoneIsSent() {
        ChannelConfig stored = ChannelConfig.disabled(BUSINESS_ID, Channel.TELEGRAM, Instant.EPOCH)
                .withCredential(TOKEN);
        when(configs.find(BUSINESS_ID, Channel.TELEGRAM)).thenReturn(Optional.of(stored));

        ChannelConfig updated = settings.update(BUSINESS_ID, Channel.TELEGRAM, true, null, null);

        assertThat(updated).isEqualTo(stored.withEnabled(true));
        verify(configs).save(updated);
        assertThat(settings.credential(BUSINESS_ID, Channel.TELEGRAM)).isEqualTo(TOKEN);
    }

    @Test
    void keepsTheStoredGmailAccountUntilItIsRemoved() {
        GmailAccount account = new GmailAccount("shop@gmail.com", "abcdefghijklmnop");
        ChannelConfig stored = ChannelConfig.disabled(BUSINESS_ID, Channel.EMAIL, Instant.EPOCH)
                .withGmailAccount(account).withEnabled(true);
        when(configs.find(BUSINESS_ID, Channel.EMAIL)).thenReturn(Optional.of(stored));

        assertThat(settings.update(BUSINESS_ID, Channel.EMAIL, false, null, null).gmailAccount()).contains(account);

        settings.removeGmailAccount(BUSINESS_ID);
        verify(configs).save(stored.withoutCredential());
    }

    @Test
    void savesNothingWhenTheChannelCannotBeEnabled() {
        assertThatThrownBy(() -> settings.update(BUSINESS_ID, Channel.DISCORD, true, null, null))
                .isInstanceOf(InvalidRequestException.class);
        verify(configs, never()).save(any());
    }
}
