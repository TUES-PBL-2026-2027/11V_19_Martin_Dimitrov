package com.notiflow.identity.application;

import com.notiflow.identity.application.port.ChannelConfigRepository;
import com.notiflow.identity.domain.ChannelConfig;
import com.notiflow.identity.domain.GmailAccount;
import com.notiflow.shared.Channel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

@Service
public class ChannelSettings implements EnabledChannels, ChannelCredentials, GmailAccounts {

    private final ChannelConfigRepository configs;
    private final Clock clock;

    ChannelSettings(ChannelConfigRepository configs, Clock clock) {
        this.configs = configs;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ChannelConfig> list(UUID businessId) {
        return Stream.of(Channel.values()).map(channel -> get(businessId, channel)).toList();
    }

    /** A null credential or Gmail account keeps the stored one. */
    @Transactional
    public ChannelConfig update(UUID businessId, Channel channel, boolean enabled, String credential,
                                GmailAccount gmailAccount) {
        ChannelConfig config = get(businessId, channel);
        if (credential != null) {
            config = config.withCredential(credential);
        }
        if (gmailAccount != null) {
            config = config.withGmailAccount(gmailAccount);
        }
        config = config.withEnabled(enabled);
        configs.save(config);
        return config;
    }

    /** Emails are sent from the platform account again. */
    @Transactional
    public void removeGmailAccount(UUID businessId) {
        configs.save(get(businessId, Channel.EMAIL).withoutCredential());
    }

    @Override
    public boolean isEnabled(UUID businessId, Channel channel) {
        return get(businessId, channel).enabled();
    }

    @Override
    public String credential(UUID businessId, Channel channel) {
        return get(businessId, channel).credential();
    }

    @Override
    public Optional<Account> gmailAccount(UUID businessId) {
        return get(businessId, Channel.EMAIL).gmailAccount()
                .map(account -> new Account(account.address(), account.appPassword()));
    }

    private ChannelConfig get(UUID businessId, Channel channel) {
        return configs.find(businessId, channel)
                .orElseGet(() -> ChannelConfig.disabled(businessId, channel, clock.instant()));
    }
}
