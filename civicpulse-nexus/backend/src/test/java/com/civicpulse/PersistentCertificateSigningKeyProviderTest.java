package com.civicpulse;

import com.civicpulse.service.PersistentCertificateSigningKeyProvider;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.PublicKey;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class PersistentCertificateSigningKeyProviderTest {
    @Test
    void reopensTheProtectedPkcs12KeyAfterRestart() throws Exception {
        Path directory = Files.createTempDirectory("civicpulse-keystore-test");
        Path keystore = directory.resolve("signing.p12");
        String password = "test-keystore-password";

        PersistentCertificateSigningKeyProvider first =
            new PersistentCertificateSigningKeyProvider(keystore.toString(), password, "test-certificate-key");
        PersistentCertificateSigningKeyProvider second =
            new PersistentCertificateSigningKeyProvider(keystore.toString(), password, "test-certificate-key");

        PublicKey firstPublic = first.currentKeyPair().getPublic();
        PublicKey secondPublic = second.currentKeyPair().getPublic();
        assertNotNull(firstPublic);
        assertNotNull(secondPublic);
        assertArrayEquals(firstPublic.getEncoded(), secondPublic.getEncoded());
    }

    @Test
    void refusesToCreateANewKeyWhenConfiguredAliasIsMissingFromExistingKeystore() throws Exception {
        Path directory = Files.createTempDirectory("civicpulse-keystore-alias-test");
        Path keystore = directory.resolve("signing.p12");
        String password = "test-keystore-password";
        PersistentCertificateSigningKeyProvider original =
            new PersistentCertificateSigningKeyProvider(keystore.toString(), password, "existing-key");

        assertThrows(IllegalStateException.class, () ->
            new PersistentCertificateSigningKeyProvider(keystore.toString(), password, "unexpected-key"));

        PersistentCertificateSigningKeyProvider reopened =
            new PersistentCertificateSigningKeyProvider(keystore.toString(), password, "existing-key");
        assertArrayEquals(original.currentKeyPair().getPublic().getEncoded(),
            reopened.currentKeyPair().getPublic().getEncoded());
    }
}
