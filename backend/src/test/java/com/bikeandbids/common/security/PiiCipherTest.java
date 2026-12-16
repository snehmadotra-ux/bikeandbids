package com.bikeandbids.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Base64;
import org.junit.jupiter.api.Test;

class PiiCipherTest {

    private static final String TEST_KEY = Base64.getEncoder()
            .encodeToString("0123456789abcdef0123456789abcdef".getBytes());

    @Test
    void encryptAndDecryptRoundTripsWithUniqueIvPerCall() {
        PiiCipher cipher = new PiiCipher(TEST_KEY);
        String chassis = "MD2A76AZ4PCE12345";

        byte[] first = cipher.encrypt(chassis);
        byte[] second = cipher.encrypt(chassis);

        assertThat(first).isNotEqualTo(second);
        assertThat(cipher.decrypt(first)).isEqualTo(chassis);
        assertThat(cipher.decrypt(second)).isEqualTo(chassis);
    }

    @Test
    void rejectTamperedCiphertext() {
        PiiCipher cipher = new PiiCipher(TEST_KEY);
        byte[] encrypted = cipher.encrypt("MH12AB1234");
        encrypted[encrypted.length - 1] ^= 0xFF;

        assertThatThrownBy(() -> cipher.decrypt(encrypted))
                .isInstanceOf(IllegalStateException.class);
    }
}
