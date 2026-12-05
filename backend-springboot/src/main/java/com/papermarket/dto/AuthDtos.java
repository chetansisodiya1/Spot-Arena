package com.papermarket.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.papermarket.dto.Views;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {
    }

    public static final String AVATAR_PATTERN =
            "^buddy:(sky|grape|lime|sunset|rose|mint|gold|ink|ocean|berry|forest|sand)(?::(none|cap|glasses|crown|headphones|party|beanie|bow))?$";

    public static class UpdateProfileRequest {
        @Size(min = 3, max = 20)
        private String username;
        private boolean usernamePresent;

        @Size(max = 40)
        private String displayName;
        private boolean displayNamePresent;

        @Size(max = 200)
        private String bio;
        private boolean bioPresent;

        @Pattern(regexp = AVATAR_PATTERN)
        private String avatarUrl;
        private boolean avatarUrlPresent;

        @Pattern(regexp = "^[A-Z]{2}$")
        private String country;
        private boolean countryPresent;

        @Pattern(regexp = "public|private")
        private String profileVisibility;
        private boolean profileVisibilityPresent;

        public String getUsername() {
            return username;
        }

        @JsonSetter("username")
        public void setUsername(String username) {
            this.username = username;
            this.usernamePresent = true;
        }

        public boolean isUsernamePresent() {
            return usernamePresent;
        }

        public String getDisplayName() {
            return displayName;
        }

        @JsonSetter("displayName")
        public void setDisplayName(String displayName) {
            this.displayName = displayName;
            this.displayNamePresent = true;
        }

        public boolean isDisplayNamePresent() {
            return displayNamePresent;
        }

        public String getBio() {
            return bio;
        }

        @JsonSetter("bio")
        public void setBio(String bio) {
            this.bio = bio;
            this.bioPresent = true;
        }

        public boolean isBioPresent() {
            return bioPresent;
        }

        public String getAvatarUrl() {
            return avatarUrl;
        }

        @JsonSetter("avatarUrl")
        public void setAvatarUrl(String avatarUrl) {
            this.avatarUrl = avatarUrl;
            this.avatarUrlPresent = true;
        }

        public boolean isAvatarUrlPresent() {
            return avatarUrlPresent;
        }

        public String getCountry() {
            return country;
        }

        @JsonSetter("country")
        public void setCountry(String country) {
            this.country = country;
            this.countryPresent = true;
        }

        public boolean isCountryPresent() {
            return countryPresent;
        }

        public String getProfileVisibility() {
            return profileVisibility;
        }

        @JsonSetter("profileVisibility")
        public void setProfileVisibility(String profileVisibility) {
            this.profileVisibility = profileVisibility;
            this.profileVisibilityPresent = true;
        }

        public boolean isProfileVisibilityPresent() {
            return profileVisibilityPresent;
        }
    }

    public record UsernameAvailability(String username, boolean available, String reason) {
    }

    public record GoogleLoginRequest(@NotBlank String credential) {
    }

    public record GoogleLoginResponse(String token, long expiresIn, Views.UserView user) {
    }
}
