package com.papermarket.repository;

import com.papermarket.entity.Asset;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AssetRepository extends JpaRepository<Asset, UUID> {
    Optional<Asset> findBySymbol(String symbol);

    @Query("select a.id from Asset a where a.symbol = :symbol")
    Optional<UUID> findIdBySymbol(@Param("symbol") String symbol);

    Optional<Asset> findBySymbolIgnoreCase(String symbol);

    Optional<Asset> findByBinanceSymbol(String binanceSymbol);

    List<Asset> findByIsActiveTrueOrderBySymbolAsc();
}
