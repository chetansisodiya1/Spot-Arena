package com.papermarket.service.impl;

import com.papermarket.entity.LedgerEntry;
import com.papermarket.entity.Wallet;
import com.papermarket.repository.AssetRepository;
import com.papermarket.repository.LedgerEntryRepository;
import com.papermarket.repository.UserRepository;
import com.papermarket.repository.WalletRepository;
import com.papermarket.service.WalletService;
import com.papermarket.util.Constants;


import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class WalletServiceImpl implements WalletService {
    private final AssetRepository assets;
    private final WalletRepository wallets;
    private final LedgerEntryRepository ledgerEntries;
    private final UserRepository users;

    public WalletServiceImpl(AssetRepository assets, WalletRepository wallets,
                         LedgerEntryRepository ledgerEntries, UserRepository users) {
        this.assets = assets;
        this.wallets = wallets;
        this.ledgerEntries = ledgerEntries;
        this.users = users;
    }

    /**
     * Guarantees the cash (USDC) wallet plus wallets for the given assets. Wallets for other
     * coins are created lazily, the first time the user touches that coin.
     */
    @Transactional
    public void ensureWallets(UUID userId) {
        ensureWallets(userId, List.of());
    }

    @Transactional
    public void ensureWallets(UUID userId, List<UUID> assetIds) {
        UUID usdcId = assetId("USDC");
        Set<UUID> wanted = new LinkedHashSet<>();
        wanted.add(usdcId);
        wanted.addAll(assetIds);

        Set<UUID> have = new HashSet<>(wallets.findAssetIdsByUserAndType(userId, "SPOT"));

        List<Wallet> missing = new ArrayList<>();
        Wallet cashWallet = null;
        for (UUID assetId : wanted) {
            if (have.contains(assetId)) {
                continue;
            }
            Wallet wallet = new Wallet();
            wallet.user = users.getReferenceById(userId);
            wallet.asset = assets.getReferenceById(assetId);
            wallet.type = "SPOT";
            wallet.balance = assetId.equals(usdcId) ? Constants.STARTING_CASH : BigDecimal.ZERO;
            wallet.lockedBalance = BigDecimal.ZERO;
            wallet.createdAt = Instant.now();
            wallet.updatedAt = Instant.now();
            missing.add(wallet);
            if (assetId.equals(usdcId)) {
                cashWallet = wallet;
            }
        }
        if (missing.isEmpty()) {
            return;
        }

        wallets.saveAll(missing);
        wallets.flush();
        if (cashWallet != null) {
            addLedger(userId, cashWallet, usdcId, "ADJUSTMENT", Constants.STARTING_CASH,
                    cashWallet.balance, "SEED", null, "Starting fake balance");
        }
    }

    @Transactional
    public Wallet getWallet(UUID userId, String symbol) {
        UUID assetId = assetId(symbol);
        return wallets.findByUser_IdAndAsset_IdAndType(userId, assetId, "SPOT")
                .orElseGet(() -> {
                    ensureWallets(userId, List.of(assetId));
                    return wallets.findByUser_IdAndAsset_IdAndType(userId, assetId, "SPOT")
                            .orElseThrow(() -> new IllegalStateException("No " + symbol + " wallet for user"));
                });
    }

    private UUID assetId(String symbol) {
        return assets.findIdBySymbol(symbol)
                .orElseThrow(() -> new IllegalStateException("Unknown asset " + symbol));
    }

    @Transactional
    public void addLedger(UUID userId, Wallet wallet, UUID assetId, String type, BigDecimal amount,
                          BigDecimal balanceAfter, String referenceType, String referenceId, String memo) {
        LedgerEntry entry = new LedgerEntry();
        entry.user = users.getReferenceById(userId);
        entry.wallet = wallet;
        entry.asset = assets.getReferenceById(assetId);
        entry.type = type;
        entry.amount = amount;
        entry.balanceAfter = balanceAfter;
        entry.referenceType = referenceType;
        entry.referenceId = referenceId;
        entry.memo = memo;
        entry.createdAt = Instant.now();
        ledgerEntries.save(entry);
    }
}
