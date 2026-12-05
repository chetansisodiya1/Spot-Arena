package com.papermarket.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

public class UserStreakRewardId implements Serializable {
    public UUID userId;
    public UUID rewardId;

    public UserStreakRewardId() {
    }

    public UserStreakRewardId(UUID userId, UUID rewardId) {
        this.userId = userId;
        this.rewardId = rewardId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UserStreakRewardId that)) return false;
        return Objects.equals(userId, that.userId) && Objects.equals(rewardId, that.rewardId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, rewardId);
    }
}
