package com.bikeandbids.common.security;

import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * Local AES-256-GCM fallback strictly for offline tests without a running Vault server.
 */
@Service
@ConditionalOnProperty(name = "app.security.pii-encryption.mode", havingValue = "local", matchIfMissing = true)
public class LocalAesPiiEncryptionService implements PiiEncryptionService {

    private static final String PREFIX = "local:v1:";
    private final PiiCipher cipher;

    public LocalAesPiiEncryptionService(@Value("${app.security.pii-encryption.base64-key}") String base64Key) {
        this.cipher = new PiiCipher(base64Key);
    }

    @Override
    public String encrypt(String plaintext) {
        if (plaintext == null) {
            return null;
        }
        return PREFIX + Base64.getEncoder().encodeToString(cipher.encrypt(plaintext));
    }

    @Override
    public String decrypt(String ciphertext) {
        if (ciphertext == null) {
            return null;
        }
        if (!ciphertext.startsWith(PREFIX)) {
            throw new IllegalStateException("Unsupported local ciphertext format");
        }
        byte[] payload = Base64.getDecoder().decode(ciphertext.substring(PREFIX.length()));
        return cipher.decrypt(payload);
    }
}
