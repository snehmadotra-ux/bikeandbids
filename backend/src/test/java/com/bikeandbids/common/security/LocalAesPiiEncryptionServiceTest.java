package com.bikeandbids.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class LocalAesPiiEncryptionServiceTest {

    private static final String TEST_KEY = Base64.getEncoder()
            .encodeToString("0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8));

    @Test
    void encryptsWithLocalPrefixAndRoundTrips() {
        LocalAesPiiEncryptionService service = new LocalAesPiiEncryptionService(TEST_KEY);

        String ciphertext = service.encrypt("MH12AB4567");

        assertThat(ciphertext).startsWith("local:v1:");
        assertThat(service.decrypt(ciphertext)).isEqualTo("MH12AB4567");
    }
}
