package com.papermarket.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.jwk.source.RemoteJWKSet;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jose.util.DefaultResourceRetriever;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.nimbusds.jwt.proc.ConfigurableJWTProcessor;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import com.papermarket.common.AppError;
import com.papermarket.common.ErrorCode;
import com.papermarket.configuration.AppProperties;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.net.MalformedURLException;
import java.net.URL;
import java.time.Instant;
import java.util.Date;
import java.util.Set;

@Service
public class GoogleTokenVerifier {
    private static final String GOOGLE_JWKS_URL = "https://www.googleapis.com/oauth2/v3/certs";
    private static final Set<String> GOOGLE_ISSUERS = Set.of(
            "accounts.google.com",
            "https://accounts.google.com"
    );

    private final AppProperties properties;
    private volatile ConfigurableJWTProcessor<SecurityContext> processor;

    @Autowired
    public GoogleTokenVerifier(AppProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    void initialize() {
        try {
            initialize(new RemoteJWKSet<>(new URL(GOOGLE_JWKS_URL), new DefaultResourceRetriever(5_000, 5_000)));
        } catch (MalformedURLException e) {
            throw new IllegalStateException("Invalid Google JWKS URL", e);
        }
    }

    GoogleTokenVerifier(AppProperties properties, JWKSource<SecurityContext> keySource) {
        this.properties = properties;
        initialize(keySource);
    }

    private void initialize(JWKSource<SecurityContext> keySource) {
        try {
            ConfigurableJWTProcessor<SecurityContext> configured = new DefaultJWTProcessor<>();
            configured.setJWSKeySelector(new JWSVerificationKeySelector<>(JWSAlgorithm.RS256, keySource));
            this.processor = configured;
        } catch (Exception e) {
            throw new IllegalStateException("Unable to configure Google token verification", e);
        }
    }

    public Claims verify(String credential) {
        if (credential == null || credential.isBlank()) {
            throw unauthorized("Missing Google credential");
        }
        String clientId = properties.getAuth().getGoogleClientId();
        if (clientId == null || clientId.isBlank()) {
            throw new AppError(ErrorCode.UNAUTHENTICATED, 401, "Google sign-in is not configured");
        }

        try {
            JWTClaimsSet claims = processor.process(SignedJWT.parse(credential), null);
            if (!GOOGLE_ISSUERS.contains(claims.getIssuer())) {
                throw unauthorized("Invalid Google token issuer");
            }
            if (claims.getAudience() == null || !claims.getAudience().contains(clientId)) {
                throw unauthorized("Invalid Google token audience");
            }
            Date expiration = claims.getExpirationTime();
            if (expiration == null || expiration.toInstant().isBefore(Instant.now())) {
                throw unauthorized("Google token expired");
            }
            Date notBefore = claims.getNotBeforeTime();
            if (notBefore != null && notBefore.toInstant().isAfter(Instant.now())) {
                throw unauthorized("Google token is not active yet");
            }
            String subject = claims.getSubject();
            if (subject == null || subject.isBlank()) {
                throw unauthorized("Google token is missing a subject");
            }
            String email = claims.getStringClaim("email");
            boolean emailVerified = Boolean.TRUE.equals(claims.getBooleanClaim("email_verified"));
            if (email == null || email.isBlank() || !emailVerified) {
                throw unauthorized("Google email is not verified");
            }
            return new Claims(
                    subject,
                    email,
                    claims.getStringClaim("name"),
                    claims.getStringClaim("picture"),
                    emailVerified
            );
        } catch (AppError e) {
            throw e;
        } catch (Exception e) {
            throw unauthorized("Invalid Google credential");
        }
    }

    private static AppError unauthorized(String message) {
        return new AppError(ErrorCode.UNAUTHENTICATED, 401, message);
    }
}
