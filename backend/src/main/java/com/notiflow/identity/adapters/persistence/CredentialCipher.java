package com.notiflow.identity.adapters.persistence;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

/** AES-256-GCM. The stored value is a random IV followed by the ciphertext and its tag. */
@Component
class CredentialCipher {

    private static final int KEY_BYTES = 32;
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecureRandom random = new SecureRandom();
    private final SecretKeySpec key;

    CredentialCipher(@Value("${notiflow.encryption-key}") String base64Key) {
        byte[] bytes = Base64.getDecoder().decode(base64Key);
        if (bytes.length != KEY_BYTES) {
            throw new IllegalArgumentException("notiflow.encryption-key must be 32 bytes in Base64");
        }
        key = new SecretKeySpec(bytes, "AES");
    }

    /** The context is authenticated, so a value copied to another context cannot be decrypted. */
    byte[] encrypt(String plaintext, String context) {
        byte[] iv = new byte[IV_BYTES];
        random.nextBytes(iv);
        byte[] ciphertext = run(Cipher.ENCRYPT_MODE, iv, context, ByteBuffer.wrap(plaintext.getBytes(StandardCharsets.UTF_8)));
        return ByteBuffer.allocate(IV_BYTES + ciphertext.length).put(iv).put(ciphertext).array();
    }

    String decrypt(byte[] encrypted, String context) {
        ByteBuffer input = ByteBuffer.wrap(encrypted);
        byte[] iv = new byte[IV_BYTES];
        input.get(iv);
        return new String(run(Cipher.DECRYPT_MODE, iv, context, input), StandardCharsets.UTF_8);
    }

    private byte[] run(int mode, byte[] iv, String context, ByteBuffer input) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(mode, key, new GCMParameterSpec(TAG_BITS, iv));
            cipher.updateAAD(context.getBytes(StandardCharsets.UTF_8));
            return cipher.doFinal(input.array(), input.position(), input.remaining());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Cannot encrypt or decrypt a credential", e);
        }
    }
}
