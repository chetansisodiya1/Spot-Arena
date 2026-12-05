package com.spotarena.service;

import com.spotarena.dto.AuthDtos;
import com.spotarena.security.Claims;
import com.spotarena.dto.Views;


import java.util.UUID;

public interface AuthService {
    Views.UserView findOrCreate(Claims claims);

    Views.ProfileView getProfile(UUID userId);

    AuthDtos.UsernameAvailability usernameAvailability(String raw, UUID selfId);

    Views.ProfileView updateProfile(UUID userId, AuthDtos.UpdateProfileRequest request);
}
