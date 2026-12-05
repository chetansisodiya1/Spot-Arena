package com.papermarket.controller;

import com.papermarket.dto.AuthDtos;
import com.papermarket.security.SecurityAttributes;
import com.papermarket.service.AuthService;
import com.papermarket.dto.Views;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
public class ProfileController {
    private final AuthService authService;

    public ProfileController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/profile")
    public Views.ProfileView profile(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        return authService.getProfile(UUID.fromString(user.id()));
    }

    @GetMapping("/username-available")
    public AuthDtos.UsernameAvailability available(
            @RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
            @RequestParam(value = "username", defaultValue = "") String username) {
        return authService.usernameAvailability(username, UUID.fromString(user.id()));
    }

    @PatchMapping("/profile")
    public Views.ProfileView update(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                    @Valid @RequestBody AuthDtos.UpdateProfileRequest request) {
        return authService.updateProfile(UUID.fromString(user.id()), request);
    }
}
