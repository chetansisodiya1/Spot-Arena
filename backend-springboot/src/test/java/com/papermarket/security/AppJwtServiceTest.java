package com.papermarket.security;

import com.papermarket.common.AppError;
import com.papermarket.configuration.AppProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidationException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppJwtServiceTest {
    private AppProperties properties;
    private AppJwtService service;

    @BeforeEach
    void setUp() {
        properties = new AppProperties();
        properties.getAuth().setJwtSecret("test-secret-at-least-32-bytes-long!");
        properties.getAuth().setJwtIssuer("papermarket-test");
        properties.getAuth().setJwtAudience("papermarket-web-test");
        properties.getAuth().setJwtTtlSeconds(300);
        service = new AppJwtService(properties);
    }

    @Test
    void issuesAndVerifiesApplicationToken() {
        String token = service.issue(new Claims("user-1", "trader@example.com", "Trader", "https://image.test/a.png", true));

        Claims claims = service.verify(token);
        assertEquals("user-1", claims.sub());
        assertEquals("trader@example.com", claims.email());
        assertEquals("Trader", claims.name());
        assertTrue(claims.emailVerified());
    }

    @Test
    void springDecoderAcceptsApplicationToken() {
        JwtDecoder decoder = new SecurityConfig().jwtDecoder(service);
        Jwt jwt = decoder.decode(service.issue(new Claims("user-1", "trader@example.com", "Trader", null, true)));

        assertEquals("user-1", jwt.getSubject());
        assertEquals("trader@example.com", jwt.getClaimAsString("email"));
    }

    @Test
    void rejectsTokenSignedWithAnotherSecret() {
        AppProperties other = new AppProperties();
        other.getAuth().setJwtSecret("another-secret-that-is-at-least-32-bytes");
        other.getAuth().setJwtIssuer("papermarket-test");
        other.getAuth().setJwtAudience("papermarket-web-test");
        String token = new AppJwtService(other).issue(new Claims("user-1", null, null, null, false));

        AppError error = assertThrows(AppError.class, () -> service.verify(token));
        assertEquals(401, error.getStatus());
    }

    @Test
    void decoderRejectsWrongAudience() {
        AppProperties other = new AppProperties();
        other.getAuth().setJwtSecret("test-secret-at-least-32-bytes-long!");
        other.getAuth().setJwtIssuer("papermarket-test");
        other.getAuth().setJwtAudience("different-audience");
        String token = new AppJwtService(other).issue(new Claims("user-1", null, null, null, false));

        JwtDecoder decoder = new SecurityConfig().jwtDecoder(service);
        assertThrows(JwtValidationException.class, () -> decoder.decode(token));
    }
}
