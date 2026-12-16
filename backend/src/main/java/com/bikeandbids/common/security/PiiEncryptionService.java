package com.bikeandbids.common.security;

/**
 * Contract for encrypting and decrypting restricted RC/chassis/owner PII.
 */
public interface PiiEncryptionService {

    String encrypt(String plaintext);

    String decrypt(String ciphertext);
}
