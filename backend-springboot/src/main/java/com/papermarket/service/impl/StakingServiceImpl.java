package com.papermarket.service.impl;

import com.papermarket.common.Errors;
import com.papermarket.dto.Views;
import com.papermarket.entity.Asset;
import com.papermarket.entity.StakingPosition;
import com.papermarket.entity.Wallet;
import com.papermarket.repository.AssetRepository;
import com.papermarket.repository.StakingPositionRepository;
import com.papermarket.repository.UserRepository;
import com.papermarket.repository.WalletRepository;
import com.papermarket.service.StakingService;
import com.papermarket.service.WalletService;
import com.papermarket.util.Time;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class StakingServiceImpl implements StakingService {
    private static final Logger log = LoggerFactory.getLogger(StakingServiceImpl.class);
    private static final Map<String, BigDecimal> APR = Map.of(
            "USDC", new BigDecimal("0.05"),
            "BTC", new BigDecimal("0.015"),
            "ETH", new BigDecimal("0.03"),
            "SOL", new BigDecimal("0.06"),
            "BNB", new BigDecimal("0.04"));

    private final StakingPositionRepository positions;
    private final WalletRepository wallets;
    private final WalletService walletService;
    private final AssetRepository assets;
    private final UserRepository users;

    public StakingServiceImpl(StakingPositionRepository positions, WalletRepository wallets,
                          WalletService walletService, AssetRepository assets, UserRepository users) {
        this.positions = positions;
        this.wallets = wallets;
        this.walletService = walletService;
        this.assets = assets;
        this.users = users;
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    public void scheduledAccrue() {
        accrue();
    }

    @Transactional
    public void accrue() {
        try {
            int updated = positions.accrue();
            if (updated > 0) {
                log.debug("Accrued rewards for {} staking positions", updated);
            }
        } catch (RuntimeException e) {
            log.warn("Staking accrual failed: {}", e.getMessage());
        }
    }

    @Transactional
    public Views.StakingPositionView stake(UUID userId, String symbol, BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw Errors.validation("Amount must be positive");
        }
        UUID assetId = assets.findIdBySymbol(symbol)
                .orElseThrow(() -> Errors.validation("Unknown asset " + symbol));

        Wallet wallet = wallets.lockByUserAndAsset(userId, assetId, "SPOT").orElse(null);
        if (wallet == null || wallet.balance.compareTo(amount) < 0) {
            throw Errors.validation("Insufficient " + symbol + " to stake");
        }
        BigDecimal balance = wallet.balance.subtract(amount);
        wallet.balance = balance;
        wallet.updatedAt = Instant.now();
        wallets.save(wallet);
        walletService.addLedger(userId, wallet, assetId, "STAKE", amount.negate(), balance,
                "STAKING", null, "Staked " + symbol);

        StakingPosition position = new StakingPosition();
        position.user = users.getReferenceById(userId);
        position.asset = assets.getReferenceById(assetId);
        position.amount = amount;
        position.apr = APR.getOrDefault(symbol, new BigDecimal("0.04"));
        position.accrued = BigDecimal.ZERO;
        position.startedAt = Instant.now();
        position.lastAccruedAt = position.startedAt;
        position.status = "ACTIVE";
        positions.save(position);
        return toView(position, symbol);
    }

    @Transactional
    public void unstake(UUID userId, UUID id) {
        StakingPosition position = positions.lockActive(id, userId)
                .orElseThrow(() -> Errors.notFound("Staking position not found"));
        String symbol = positions.findSymbolById(id)
                .orElseThrow(() -> Errors.notFound("Staking position not found"));
        UUID assetId = assets.findIdBySymbol(symbol)
                .orElseThrow(() -> Errors.notFound("Asset not found"));

        Wallet wallet = wallets.lockByUserAndAsset(userId, assetId, "SPOT")
                .orElseThrow(() -> Errors.notFound("Wallet not found"));
        BigDecimal payout = position.amount.add(position.accrued);
        BigDecimal balance = wallet.balance.add(payout);
        wallet.balance = balance;
        wallet.updatedAt = Instant.now();
        wallets.save(wallet);

        position.status = "UNSTAKED";
        position.unstakedAt = Instant.now();
        positions.save(position);

        walletService.addLedger(userId, wallet, assetId, "UNSTAKE", payout, balance,
                "STAKING", null, "Unstaked " + symbol + " + rewards");
    }

    @Transactional(readOnly = true)
    public List<Views.StakingPositionView> list(UUID userId) {
        return positions.findByUser_IdOrderByStartedAtDesc(userId).stream()
                .map(position -> toView(position, position.asset.symbol))
                .toList();
    }

    private Views.StakingPositionView toView(StakingPosition position, String symbol) {
        return new Views.StakingPositionView(
                position.id.toString(),
                symbol,
                position.amount.doubleValue(),
                position.apr.doubleValue(),
                position.accrued.doubleValue(),
                position.status,
                Time.iso(position.startedAt));
    }
}
