package com.papermarket.service.impl;

import com.papermarket.common.PriceFeed;
import com.papermarket.dto.Views;
import com.papermarket.entity.Position;
import com.papermarket.entity.Wallet;
import com.papermarket.repository.AssetRepository;
import com.papermarket.repository.PositionRepository;
import com.papermarket.repository.WalletRepository;
import com.papermarket.service.FundingService;
import com.papermarket.service.WalletService;
import com.papermarket.util.FundingMath;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class FundingServiceImpl implements FundingService {
    private static final Logger log = LoggerFactory.getLogger(FundingServiceImpl.class);
    private static final long FUNDING_INTERVAL_MS = 8L * 60 * 60 * 1000;
    private static final BigDecimal DEFAULT_RATE = new BigDecimal("0.0001");

    private final PositionRepository positions;
    private final WalletRepository wallets;
    private final WalletService walletService;
    private final AssetRepository assets;
    private final PriceFeed market;
    private final TransactionTemplate transaction;

    public FundingServiceImpl(PositionRepository positions, WalletRepository wallets, WalletService walletService,
                          AssetRepository assets, PriceFeed market, PlatformTransactionManager transactionManager) {
        this.positions = positions;
        this.wallets = wallets;
        this.walletService = walletService;
        this.assets = assets;
        this.market = market;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    @Scheduled(fixedDelay = 60L * 60 * 1000, initialDelay = 60L * 60 * 1000)
    public void scheduled() {
        applyAll();
    }

    public int applyAll() {
        Instant cutoff = Instant.now().minusMillis(FUNDING_INTERVAL_MS);
        return applyRows(positions.findDuePerpIds(cutoff));
    }

    public int applyToUser(UUID userId) {
        return applyRows(positions.findOpenPerpIdsByUser(userId));
    }

    /** Loads due positions with their symbols in one query, then settles each in its own transaction. */
    private int applyRows(List<UUID> positionIds) {
        UUID usdcId = assets.findIdBySymbol("USDC").orElse(null);
        if (usdcId == null) {
            return 0;
        }
        int applied = 0;
        for (UUID positionId : positionIds) {
            UUID userId = positions.findUserIdById(positionId).orElse(null);
            String symbol = positions.findSymbolById(positionId).orElse(null);
            if (userId == null || symbol == null) {
                continue;
            }
            try {
                Boolean ok = transaction.execute(status -> applyToPosition(positionId, userId, symbol, usdcId));
                if (Boolean.TRUE.equals(ok)) {
                    applied += 1;
                }
            } catch (RuntimeException e) {
                log.warn("Funding failed for position {}: {}", positionId, e.getMessage());
            }
        }
        if (applied > 0) {
            log.info("Applied funding to {} perpetual positions", applied);
        }
        return applied;
    }

    private boolean applyToPosition(UUID positionId, UUID userId, String symbol, UUID usdcId) {
        Views.Ticker ticker = market.getTicker(symbol);
        if (ticker == null) {
            return false;
        }
        BigDecimal mark = BigDecimal.valueOf(ticker.price());

        // Follow the trading fill lock order (wallet, then position) to avoid deadlocks.
        Wallet wallet = wallets.lockByUserAndAsset(userId, usdcId, "SPOT").orElse(null);
        if (wallet == null) {
            return false;
        }
        Position current = positions.lockOpenById(positionId).orElse(null);
        if (current == null) {
            return false;
        }
        Instant now = Instant.now();
        if (current.lastFundingAt != null
                && now.toEpochMilli() - current.lastFundingAt.toEpochMilli() < FUNDING_INTERVAL_MS) {
            return false;
        }

        BigDecimal rate = current.fundingRate == null ? DEFAULT_RATE : current.fundingRate;
        BigDecimal amount = FundingMath.amount(current.quantity, mark, rate, current.direction);
        BigDecimal balance = wallet.balance.add(amount);
        wallet.balance = balance;
        wallet.updatedAt = now;
        wallets.save(wallet);

        current.lastFundingAt = now;
        positions.save(current);

        walletService.addLedger(userId, wallet, usdcId, "FUNDING", amount, balance,
                "FUNDING", null, symbol + " " + current.direction + " funding");
        return true;
    }
}
