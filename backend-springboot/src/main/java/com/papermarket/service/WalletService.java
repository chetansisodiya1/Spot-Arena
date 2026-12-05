package com.papermarket.service;

import com.papermarket.entity.Wallet;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface WalletService {
    void ensureWallets(UUID userId);

    void ensureWallets(UUID userId, List<UUID> assetIds);

    Wallet getWallet(UUID userId, String symbol);

    void addLedger(UUID userId, Wallet wallet, UUID assetId, String type, BigDecimal amount,
                   BigDecimal balanceAfter, String referenceType, String referenceId, String memo);
}
