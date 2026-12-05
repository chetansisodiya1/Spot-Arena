package com.papermarket.service.impl;

import com.papermarket.common.AppError;
import com.papermarket.common.ErrorCode;
import com.papermarket.entity.User;
import com.papermarket.repository.UserRepository;
import com.papermarket.repository.UserSettingsRepository;
import com.papermarket.security.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceImplTest {
    @Mock
    private UserRepository users;

    @Mock
    private UserSettingsRepository settings;

    private AuthServiceImpl service;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        service = new AuthServiceImpl(users, settings);
    }

    @Test
    void rejectsDuplicateEmailForDifferentGoogleSubject() {
        User existing = new User();
        existing.id = UUID.randomUUID();
        existing.authSubject = "different-google-subject";
        existing.email = "trader@example.com";
        existing.username = "trader-existing";

        when(users.findByAuthSubject("google-user-2")).thenReturn(Optional.empty());
        when(users.findByEmailIgnoreCase("trader@example.com")).thenReturn(Optional.of(existing));

        Claims claims = new Claims("google-user-2", "trader@example.com", "Trader", null, true);
        AppError error = assertThrows(AppError.class, () -> service.findOrCreate(claims));

        assertEquals(409, error.getStatus());
        assertEquals(ErrorCode.CONFLICT, error.getCode());
        assertEquals("An account with this email already exists. Sign in with the same Google account.",
                error.getMessage());
        verify(users, never()).save(any(User.class));
    }
}
