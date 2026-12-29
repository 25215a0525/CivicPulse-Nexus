package com.civicpulse.service;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import javax.security.auth.x500.X500Principal;
import java.security.Security;
import org.bouncycastle.cert.X509CertificateHolder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("!test")
public class PersistentCertificateSigningKeyProvider implements CertificateSigningKeyProvider {
    private final KeyPair keyPair;
    private final String keyId;

    public PersistentCertificateSigningKeyProvider(
            @Value("${certificate.keystore.path:}") String keystorePath,
            @Value("${certificate.keystore.password:}") String keystorePassword,
            @Value("${certificate.keystore.alias:civicpulse-certificate}") String alias) {
        if (keystorePath == null || keystorePath.isBlank())
            throw new IllegalStateException("CERTIFICATE_KEYSTORE_PATH must point to a protected PKCS12 keystore.");
        if (keystorePassword == null || keystorePassword.isBlank())
            throw new IllegalStateException("CERTIFICATE_KEYSTORE_PASSWORD is required and must not be committed.");

        try {
            Security.addProvider(new BouncyCastleProvider());
            Path path = Path.of(keystorePath).toAbsolutePath();
            Files.createDirectories(path.getParent());
            KeyStore keyStore = KeyStore.getInstance("PKCS12");
            boolean keystoreAlreadyExists = Files.exists(path);

            char[] password = keystorePassword.toCharArray();
            if (keystoreAlreadyExists) {
                try (FileInputStream input = new FileInputStream(path.toFile())) {
                    keyStore.load(input, password);
                }
            } else {
                keyStore.load(null, password);
            }

            java.security.Key key = keyStore.getKey(alias, password);
            if (key instanceof PrivateKey privateKey) {
                Certificate storedCertificate = keyStore.getCertificate(alias);
                if (!(storedCertificate instanceof X509Certificate x509))
                    throw new IllegalStateException("The configured certificate alias does not contain an X.509 certificate.");
                this.keyPair = new KeyPair(x509.getPublicKey(), privateKey);
                this.keyId = Integer.toHexString(x509.getPublicKey().hashCode());
                return;
            }
            if (keystoreAlreadyExists) {
                throw new IllegalStateException(
                    "Configured certificate signing alias '" + alias
                        + "' was not found in the existing PKCS12 keystore; refusing to create a replacement key.");
            }

            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            KeyPair generated = generator.generateKeyPair();
            X500Principal subject = new X500Principal("CN=CivicPulse Certificate Signing");
            Instant now = Instant.now();
            JcaX509v3CertificateBuilder builder = new JcaX509v3CertificateBuilder(
                subject,
                java.math.BigInteger.valueOf(now.toEpochMilli()),
                Date.from(now),
                Date.from(now.plus(3650, ChronoUnit.DAYS)),
                subject,
                generated.getPublic());
            X509CertificateHolder holder = builder.build(
                new JcaContentSignerBuilder("SHA256WithRSA").setProvider("BC").build(generated.getPrivate()));
            X509Certificate certificate = new JcaX509CertificateConverter()
                .setProvider("BC")
                .getCertificate(holder);

            keyStore.setKeyEntry(alias, generated.getPrivate(), password,
                new java.security.cert.Certificate[]{certificate});
            try (FileOutputStream output = new FileOutputStream(path.toFile())) {
                keyStore.store(output, password);
            }
            this.keyPair = generated;
            this.keyId = Integer.toHexString(generated.getPublic().hashCode());
        } catch (Exception ex) {
            throw new IllegalStateException("Could not initialize the protected certificate signing keystore.", ex);
        }
    }

    @Override
    public KeyPair currentKeyPair() {
        return keyPair;
    }

    @Override
    public String keyId() {
        return keyId;
    }
}
