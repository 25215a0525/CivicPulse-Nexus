package com.civicpulse;

import com.civicpulse.service.CertificateSigningKeyProvider;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("test")
public class TestCertificateSigningKeyProvider implements CertificateSigningKeyProvider {
    private final KeyPair keyPair;

    public TestCertificateSigningKeyProvider() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            this.keyPair = generator.generateKeyPair();
        } catch (Exception ex) {
            throw new IllegalStateException("Could not create test certificate signing key.", ex);
        }
    }

    @Override
    public KeyPair currentKeyPair() {
        return keyPair;
    }

    @Override
    public String keyId() {
        return "TEST-" + Integer.toHexString(keyPair.getPublic().hashCode());
    }
}
