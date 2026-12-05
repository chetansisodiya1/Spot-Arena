package com.papermarket.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.papermarket.common.AppError;
import com.papermarket.configuration.AppProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GoogleTokenVerifierTest {
    private static final String CLIENT_ID = "test-client.apps.googleusercontent.com";

    private RSAKey rsaKey;
    private GoogleTokenVerifier verifier;

    @BeforeEach
    void setUp() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair pair = generator.generateKeyPair();
        rsaKey = new RSAKey.Builder((RSAPublicKey) pair.getPublic())
                .privateKey((RSAPrivateKey) pair.getPrivate())
                .keyID("test-key")
                .build();

        AppProperties properties = new AppProperties();
        properties.getAuth().setGoogleClientId(CLIENT_ID);
        verifier = new GoogleTokenVerifier(properties, new ImmutableJWKSet<>(new JWKSet(rsaKey.toPublicJWK())));
    }

    @Test
    void verifiesGoogleIdentityToken() throws Exception {
        String token = token("https://accounts.google.com", CLIENT_ID, "google-user-1",
                Instant.now().plusSeconds(300));

        Claims claims = verifier.verify(token);
        assertEquals("google-user-1", claims.sub());
        assertEquals("trader@example.com", claims.email());
        assertEquals("Trader", claims.name());
        assertTrue(claims.emailVerified());
    }

    @Test
    void acceptsGoogleIssuerWithoutScheme() throws Exception {
        Claims claims = verifier.verify(token("accounts.google.com", CLIENT_ID, "google-user-1",
                Instant.now().plusSeconds(300)));
        assertEquals("google-user-1", claims.sub());
    }

    @Test
    void rejectsWrongAudience() throws Exception {
        String token = token("https://accounts.google.com", "other-client", "google-user-1",
                Instant.now().plusSeconds(300));
        assertUnauthorized(token);
    }

    @Test
    void rejectsWrongIssuer() throws Exception {
        String token = token("https://evil.example", CLIENT_ID, "google-user-1",
                Instant.now().plusSeconds(300));
        assertUnauthorized(token);
    }

    @Test
    void rejectsExpiredToken() throws Exception {
        String token = token("https://accounts.google.com", CLIENT_ID, "google-user-1",
                Instant.now().minusSeconds(60));
        assertUnauthorized(token);
    }

    @Test
    void rejectsUnverifiedEmail() throws Exception {
        String token = token("https://accounts.google.com", CLIENT_ID, "google-user-1",
                "trader@example.com", false, Instant.now().plusSeconds(300));
        assertUnauthorized(token, "Google email is not verified");
    }

    @Test
    void rejectsMissingEmail() throws Exception {
        String token = token("https://accounts.google.com", CLIENT_ID, "google-user-1",
                null, true, Instant.now().plusSeconds(300));
        assertUnauthorized(token, "Google email is not verified");
    }

    private void assertUnauthorized(String token) {
        AppError error = assertThrows(AppError.class, () -> verifier.verify(token));
        assertEquals(401, error.getStatus());
    }

    private void assertUnauthorized(String token, String message) {
        AppError error = assertThrows(AppError.class, () -> verifier.verify(token));
        assertEquals(401, error.getStatus());
        assertEquals(message, error.getMessage());
    }

    private String token(String issuer, String audience, String subject, Instant expiresAt) throws Exception {
        return token(issuer, audience, subject, "trader@example.com", true, expiresAt);
    }

    private String token(String issuer, String audience, String subject, String email,
                         boolean emailVerified, Instant expiresAt) throws Exception {
        JWTClaimsSet.Builder builder = new JWTClaimsSet.Builder()
                .issuer(issuer)
                .subject(subject)
                .audience(List.of(audience))
                .claim("name", "Trader")
                .claim("email_verified", emailVerified)
                .issueTime(Date.from(Instant.now().minusSeconds(5)))
                .expirationTime(Date.from(expiresAt));
        if (email != null) {
            builder.claim("email", email);
        }
        JWTClaimsSet claims = builder.build();
        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(rsaKey.getKeyID()).build(), claims);
        jwt.sign(new RSASSASigner(rsaKey));
        return jwt.serialize();
    }
}
