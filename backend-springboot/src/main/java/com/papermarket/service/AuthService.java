package com.papermarket.service;

import com.papermarket.dto.AuthDtos;
import com.papermarket.security.Claims;
import com.papermarket.dto.Views;


import java.util.UUID;

public interface AuthService {
    Views.UserView findOrCreate(Claims claims);

    Views.ProfileView getProfile(UUID userId);

    AuthDtos.UsernameAvailability usernameAvailability(String raw, UUID selfId);

    Views.ProfileView updateProfile(UUID userId, AuthDtos.UpdateProfileRequest request);
}
