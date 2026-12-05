package com.papermarket.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.papermarket.common.AppError;
import com.papermarket.common.ErrorCode;
import com.papermarket.configuration.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.text.ParseException;
import java.time.Instant;
import java.util.Date;
import java.util.List;

@Service
public class AppJwtService {
    private static final Logger log = LoggerFactory.getLogger(AppJwtService.class);

    private final AppProperties properties;
    private final SecretKey key;

    public AppJwtService(AppProperties properties) {
        this.properties = properties;
        this.key = deriveKey(properties.getAuth().getJwtSecret());
    }

    public String issue(Claims claims) {
        Instant now = Instant.now();
        JWTClaimsSet.Builder builder = new JWTClaimsSet.Builder()
                .issuer(getIssuer())
                .audience(getAudience())
                .subject(claims.sub())
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(getTtlSeconds())));
        if (claims.email() != null && !claims.email().isBlank()) {
            builder.claim("email", claims.email());
        }
        if (claims.name() != null && !claims.name().isBlank()) {
            builder.claim("name", claims.name());
        }
        if (claims.picture() != null && !claims.picture().isBlank()) {
            builder.claim("picture", claims.picture());
        }
        builder.claim("email_verified", claims.emailVerified());

        try {
            SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), builder.build());
            jwt.sign(new MACSigner(key));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException("Unable to sign application token", e);
        }
    }

    public Claims verify(String token) {
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            if (!jwt.verify(new MACVerifier(key))) {
                throw unauthorized("Invalid token signature");
            }
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            if (!getIssuer().equals(claims.getIssuer())) {
                throw unauthorized("Invalid token issuer");
            }
            List<String> audience = claims.getAudience();
            if (audience == null || !audience.contains(getAudience())) {
                throw unauthorized("Invalid token audience");
            }
            Date expiration = claims.getExpirationTime();
            if (expiration == null || expiration.toInstant().isBefore(Instant.now())) {
                throw unauthorized("Token expired");
            }
            String subject = claims.getSubject();
            if (subject == null || subject.isBlank()) {
                throw unauthorized("Missing token subject");
            }
            return new Claims(
                    subject,
                    claims.getStringClaim("email"),
                    claims.getStringClaim("name"),
                    claims.getStringClaim("picture"),
                    Boolean.TRUE.equals(claims.getBooleanClaim("email_verified"))
            );
        } catch (ParseException | JOSEException e) {
            throw unauthorized("Invalid token");
        }
    }

    public SecretKey getKey() {
        return key;
    }

    public String getIssuer() {
        return properties.getAuth().getJwtIssuer();
    }

    public String getAudience() {
        return properties.getAuth().getJwtAudience();
    }

    public long getTtlSeconds() {
        return properties.getAuth().getJwtTtlSeconds();
    }

    private static SecretKey deriveKey(String configuredSecret) {
        byte[] secret;
        if (configuredSecret == null || configuredSecret.isBlank()) {
            secret = new byte[32];
            new SecureRandom().nextBytes(secret);
            log.warn("JWT_SECRET is not set; generated an ephemeral development key");
        } else {
            secret = configuredSecret.getBytes(StandardCharsets.UTF_8);
            if (secret.length < 32) {
                try {
                    secret = MessageDigest.getInstance("SHA-256").digest(secret);
                    log.warn("JWT_SECRET is shorter than 32 bytes; deriving the signing key with SHA-256");
                } catch (NoSuchAlgorithmException e) {
                    throw new IllegalStateException("SHA-256 is not available", e);
                }
            }
        }
        return new SecretKeySpec(secret, "HmacSHA256");
    }

    private static AppError unauthorized(String message) {
        return new AppError(ErrorCode.UNAUTHENTICATED, 401, message);
    }
}
