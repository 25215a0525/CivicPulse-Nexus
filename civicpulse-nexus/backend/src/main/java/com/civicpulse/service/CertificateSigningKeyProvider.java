package com.civicpulse.service;

import java.security.KeyPair;

public interface CertificateSigningKeyProvider {
    KeyPair currentKeyPair();
    String keyId();
}
