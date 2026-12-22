package com.notiflow.identity.adapters.persistence;

import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CredentialCipherTest {

    final CredentialCipher cipher = new CredentialCipher(key(32));

    @Test
    void decryptsWhatItEncrypted() {
        assertThat(cipher.decrypt(cipher.encrypt("секрет", "a"), "a")).isEqualTo("секрет");
    }

    @Test
    void encryptsTheSameValueDifferentlyEachTime() {
        assertThat(cipher.encrypt("secret", "a")).isNotEqualTo(cipher.encrypt("secret", "a"));
    }

    @Test
    void rejectsAChangedValueOrAnotherContext() {
        byte[] encrypted = cipher.encrypt("secret", "a");
        assertThatThrownBy(() -> cipher.decrypt(encrypted, "b")).isInstanceOf(IllegalStateException.class);

        encrypted[encrypted.length - 1] ^= 1;
        assertThatThrownBy(() -> cipher.decrypt(encrypted, "a")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsAShortKey() {
        assertThatThrownBy(() -> new CredentialCipher(key(16))).isInstanceOf(IllegalArgumentException.class);
    }

    private static String key(int bytes) {
        return Base64.getEncoder().encodeToString(new byte[bytes]);
    }
}
