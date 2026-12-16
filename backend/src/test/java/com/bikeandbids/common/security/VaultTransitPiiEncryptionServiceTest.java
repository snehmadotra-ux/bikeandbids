package com.bikeandbids.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.vault.core.VaultOperations;
import org.springframework.vault.core.VaultTransitOperations;

@ExtendWith(MockitoExtension.class)
class VaultTransitPiiEncryptionServiceTest {

    @Mock
    private VaultOperations vaultOperations;
    @Mock
    private VaultTransitOperations transitOperations;

    @Test
    void delegatesEncryptAndDecryptToVaultTransitKey() {
        when(vaultOperations.opsForTransit()).thenReturn(transitOperations);
        when(transitOperations.encrypt("bikefax-pii", "CHASSIS-9988")).thenReturn("vault:v1:encrypted");
        when(transitOperations.decrypt("bikefax-pii", "vault:v1:encrypted")).thenReturn("CHASSIS-9988");

        VaultTransitPiiEncryptionService service =
                new VaultTransitPiiEncryptionService(vaultOperations, "bikefax-pii");

        String encrypted = service.encrypt("CHASSIS-9988");
        String decrypted = service.decrypt(encrypted);

        assertThat(encrypted).isEqualTo("vault:v1:encrypted");
        assertThat(decrypted).isEqualTo("CHASSIS-9988");
        verify(transitOperations).encrypt("bikefax-pii", "CHASSIS-9988");
        verify(transitOperations).decrypt("bikefax-pii", "vault:v1:encrypted");
    }
}
