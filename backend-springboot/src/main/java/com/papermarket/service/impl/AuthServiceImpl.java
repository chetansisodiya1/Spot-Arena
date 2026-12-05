package com.papermarket.service.impl;

import com.papermarket.common.Errors;
import com.papermarket.dto.AuthDtos;
import com.papermarket.dto.Views;
import com.papermarket.entity.User;
import com.papermarket.entity.UserSettings;
import com.papermarket.repository.UserRepository;
import com.papermarket.repository.UserSettingsRepository;
import com.papermarket.security.Claims;
import com.papermarket.service.AuthService;
import com.papermarket.util.Constants;
import com.papermarket.util.Time;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthServiceImpl implements AuthService {
    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final UserRepository users;
    private final UserSettingsRepository settings;

    public AuthServiceImpl(UserRepository users, UserSettingsRepository settings) {
        this.users = users;
        this.settings = settings;
    }

    @Override
    @Transactional
    public Views.UserView findOrCreate(Claims claims) {
        Optional<User> existing = users.findByAuthSubject(claims.sub());
        if (existing.isPresent()) {
            User user = existing.get();
            boolean dirty = false;

            boolean placeholderEmail = user.email != null && user.email.endsWith("@placeholder.local");
            if (placeholderEmail && claims.email() != null) {
                user.email = claims.email();
                if (claims.emailVerified()) {
                    user.emailVerifiedAt = Instant.now();
                }
                dirty = true;
            }
            if ((user.displayName == null || user.displayName.isBlank()) && claims.name() != null) {
                user.displayName = claims.name();
                dirty = true;
            }
            if ((user.avatarUrl == null || user.avatarUrl.isBlank()) && claims.picture() != null) {
                user.avatarUrl = claims.picture();
                dirty = true;
            }
            Instant last = user.lastLoginAt;
            if (last == null || Duration.between(last, Instant.now()).toMinutes() > 5) {
                user.lastLoginAt = Instant.now();
                dirty = true;
            }
            if (dirty) {
                user.updatedAt = Instant.now();
                user = users.save(user);
            }
            return toView(user);
        }

        String email = claims.email() != null ? claims.email() : claims.sub() + "@placeholder.local";
        if (users.findByEmailIgnoreCase(email).isPresent()) {
            throw Errors.conflict("An account with this email already exists. Sign in with the same Google account.");
        }
        String local = email.contains("@") ? email.substring(0, email.indexOf('@')) : email;
        String base = slugify(local != null && !local.isBlank() ? local : (claims.name() != null ? claims.name() : "trader"));
        String suffix = claims.sub().length() > 6 ? claims.sub().substring(0, 6) : claims.sub();
        String username = base + "-" + suffix;

        User user = new User();
        user.authSubject = claims.sub();
        user.email = email;
        user.username = username;
        user.displayName = claims.name();
        user.avatarUrl = claims.picture();
        user.emailVerifiedAt = claims.emailVerified() ? Instant.now() : null;
        user.lastLoginAt = Instant.now();
        user.createdAt = Instant.now();
        user.updatedAt = Instant.now();
        try {
            user = users.save(user);
            UserSettings userSettings = new UserSettings();
            userSettings.userId = user.id;
            settings.save(userSettings);
            log.info("Provisioned user {}", user.id);
            return toView(user);
        } catch (DataIntegrityViolationException e) {
            Optional<User> retry = users.findByAuthSubject(claims.sub());
            if (retry.isPresent()) {
                return toView(retry.get());
            }
            throw e;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Views.ProfileView getProfile(UUID userId) {
        User user = users.findById(userId).orElseThrow(() -> Errors.notFound("User not found"));
        return toProfile(user);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthDtos.UsernameAvailability usernameAvailability(String raw, UUID selfId) {
        String username = normalizeUsername(raw);
        String reason = usernameProblem(username, selfId);
        return new AuthDtos.UsernameAvailability(username, reason == null, reason);
    }

    @Override
    @Transactional
    public Views.ProfileView updateProfile(UUID userId, AuthDtos.UpdateProfileRequest request) {
        User user = users.findById(userId).orElseThrow(() -> Errors.notFound("User not found"));
        if (request.isUsernamePresent()) {
            String username = normalizeUsername(request.getUsername());
            String reason = usernameProblem(username, userId);
            if (reason != null) {
                if (reason.contains("taken")) {
                    throw Errors.conflict(reason);
                }
                throw Errors.validation(reason);
            }
            user.username = username;
            user.usernameConfirmedAt = Instant.now();
        }
        if (request.isDisplayNamePresent()) {
            user.displayName = trimToNull(request.getDisplayName());
        }
        if (request.isBioPresent()) {
            user.bio = trimToNull(request.getBio());
        }
        if (request.isAvatarUrlPresent()) {
            user.avatarUrl = request.getAvatarUrl();
        }
        if (request.isCountryPresent()) {
            user.country = request.getCountry();
        }
        if (request.isProfileVisibilityPresent()) {
            user.profileVisibility = request.getProfileVisibility();
        }
        user.updatedAt = Instant.now();
        try {
            user = users.save(user);
        } catch (DataIntegrityViolationException e) {
            if (String.valueOf(e.getMessage()).contains("users_username_idx")) {
                throw Errors.conflict("That username is taken.");
            }
            throw e;
        }
        return toProfile(user);
    }

    private String usernameProblem(String username, UUID selfId) {
        if (!username.matches("^[a-z0-9_]{3,20}$")) {
            return "Use 3\u201320 lowercase letters, numbers or underscores.";
        }
        if (Constants.RESERVED_USERNAMES.contains(username)) {
            return "That username is reserved.";
        }
        if (users.existsByUsernameIgnoreCaseAndIdNot(username, selfId)) {
            return "That username is taken.";
        }
        return null;
    }

    private static String normalizeUsername(String raw) {
        return raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static Views.ProfileView toProfile(User user) {
        return new Views.ProfileView(
                user.id.toString(),
                user.email,
                user.username,
                user.displayName,
                user.avatarUrl,
                user.bio,
                user.country,
                "public".equals(user.profileVisibility) ? "public" : "private",
                user.usernameConfirmedAt == null,
                Time.iso(user.createdAt));
    }

    private static String slugify(String value) {
        String slug = value.toLowerCase().replaceAll("[^a-z0-9]+", "");
        if (slug.length() > 20) {
            slug = slug.substring(0, 20);
        }
        return slug.isEmpty() ? "trader" : slug;
    }

    public static Views.UserView toView(User user) {
        return new Views.UserView(
                user.id.toString(),
                user.email,
                user.username,
                user.displayName,
                user.avatarUrl,
                user.usernameConfirmedAt == null);
    }
}
