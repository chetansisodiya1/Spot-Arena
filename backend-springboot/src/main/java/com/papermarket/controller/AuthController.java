package com.papermarket.controller;

import com.papermarket.dto.AuthDtos;
import com.papermarket.dto.Views;
import com.papermarket.security.AppJwtService;
import com.papermarket.security.Claims;
import com.papermarket.security.GoogleTokenVerifier;
import com.papermarket.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final GoogleTokenVerifier googleTokenVerifier;
    private final AuthService authService;
    private final AppJwtService appJwtService;

    public AuthController(GoogleTokenVerifier googleTokenVerifier, AuthService authService,
                          AppJwtService appJwtService) {
        this.googleTokenVerifier = googleTokenVerifier;
        this.authService = authService;
        this.appJwtService = appJwtService;
    }

    @PostMapping("/google")
    public AuthDtos.GoogleLoginResponse google(@Valid @RequestBody AuthDtos.GoogleLoginRequest request) {
        Claims claims = googleTokenVerifier.verify(request.credential());
        Views.UserView user = authService.findOrCreate(claims);
        String token = appJwtService.issue(claims);
        return new AuthDtos.GoogleLoginResponse(token, appJwtService.getTtlSeconds(), user);
    }
}
