package com.papermarket.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

public class UserBadgeId implements Serializable {
    public UUID userId;
    public UUID badgeId;

    public UserBadgeId() {
    }

    public UserBadgeId(UUID userId, UUID badgeId) {
        this.userId = userId;
        this.badgeId = badgeId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UserBadgeId that)) return false;
        return Objects.equals(userId, that.userId) && Objects.equals(badgeId, that.badgeId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, badgeId);
    }
}
