package com.papermarket.entity;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class CandleId implements Serializable {
    public UUID assetId;
    public String interval;
    public Instant openTime;

    public CandleId() {
    }

    public CandleId(UUID assetId, String interval, Instant openTime) {
        this.assetId = assetId;
        this.interval = interval;
        this.openTime = openTime;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CandleId that)) return false;
        return Objects.equals(assetId, that.assetId)
                && Objects.equals(interval, that.interval)
                && Objects.equals(openTime, that.openTime);
    }

    @Override
    public int hashCode() {
        return Objects.hash(assetId, interval, openTime);
    }
}
