package com.bikeandbids.common.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.vault.core.VaultOperations;

/**
 * Encryption-as-a-Service adapter backed by HashiCorp Vault's Transit engine.
 * Master encryption keys stay inside Vault and never enter Spring Boot memory.
 */
@Service
@ConditionalOnProperty(name = "app.security.pii-encryption.mode", havingValue = "vault")
public class VaultTransitPiiEncryptionService implements PiiEncryptionService {

    private final VaultOperations vaultOperations;
    private final String transitKey;

    public VaultTransitPiiEncryptionService(
            VaultOperations vaultOperations,
            @Value("${app.security.pii-encryption.transit-key:bikefax-pii}") String transitKey
    ) {
        this.vaultOperations = vaultOperations;
        this.transitKey = transitKey;
    }

    @Override
    public String encrypt(String plaintext) {
        if (plaintext == null) {
            return null;
        }
        return vaultOperations.opsForTransit().encrypt(transitKey, plaintext);
    }

    @Override
    public String decrypt(String ciphertext) {
        if (ciphertext == null) {
            return null;
        }
        return vaultOperations.opsForTransit().decrypt(transitKey, ciphertext);
    }
}
