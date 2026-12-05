package com.spotarena.repository;

import com.spotarena.entity.Candle;
import com.spotarena.entity.CandleId;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface CandleRepository extends JpaRepository<Candle, CandleId> {
    List<Candle> findByAssetIdAndIntervalAndOpenTimeGreaterThanEqualOrderByOpenTimeAsc(
            UUID assetId, String interval, Instant from);
}
