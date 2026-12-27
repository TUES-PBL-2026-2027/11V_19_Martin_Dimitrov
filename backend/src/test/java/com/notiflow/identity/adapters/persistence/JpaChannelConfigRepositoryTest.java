package com.notiflow.identity.adapters.persistence;

import com.notiflow.shared.Channel;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JpaChannelConfigRepositoryTest {

    final ChannelConfigJpaRepository rows = mock();
    final JpaChannelConfigRepository configs = new JpaChannelConfigRepository(rows,
            new CredentialCipher(Base64.getEncoder().encodeToString(new byte[32])));

    /** The encrypted values are fixed: a change that cannot read them breaks the credentials already stored. */
    @ParameterizedTest
    @CsvSource(textBlock = """
            TELEGRAM, 123456:aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa, \
            AAECAwQFBgcICQoLufkAZjXLtZijGTOEnGK/bTUNyfve/O6XrqqFauxUbg6Nlt3ELQZQnVmxVph7R1V6NGbT0AChWS6Xew==
            DISCORD, https://discord.com/api/webhooks/123/abc_DEF-1, \
            AAECAwQFBgcICQoL4L9HInPHoNamESGGknG6IjcDxbXe7ebZuK6GY+JaZBzDxo6WYwZTn2eUiMyDjFXdw2BNyYPAuOqmGdmF8Bo=
            """)
    void readsCredentialsStoredEarlier(Channel channel, String credential, String stored) {
        ChannelConfigEntity row = new ChannelConfigEntity();
        row.businessId = new UUID(0, 1);
        row.channel = channel;
        row.settingsEncrypted = Base64.getDecoder().decode(stored);
        when(rows.findByBusinessIdAndChannel(row.businessId, channel)).thenReturn(Optional.of(row));

        assertThat(configs.find(row.businessId, channel).orElseThrow().credential()).isEqualTo(credential);
    }
}
