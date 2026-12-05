package com.papermarket.repository;

import com.papermarket.entity.Wallet;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WalletRepository extends JpaRepository<Wallet, UUID> {
    List<Wallet> findByUser_Id(UUID userId);

    List<Wallet> findByUser_IdAndType(UUID userId, String type);

    Optional<Wallet> findByUser_IdAndAsset_IdAndType(UUID userId, UUID assetId, String type);

    @Query("select w.asset.id from Wallet w where w.user.id = :userId and w.type = :type")
    List<UUID> findAssetIdsByUserAndType(@Param("userId") UUID userId, @Param("type") String type);

    interface CashRow {
        UUID getUserId();

        java.math.BigDecimal getBalance();

        java.math.BigDecimal getLockedBalance();
    }

    @Query("select w.user.id as userId, w.balance as balance, w.lockedBalance as lockedBalance "
            + "from Wallet w join w.asset a where a.symbol = 'USDC' and w.type = 'SPOT'")
    List<CashRow> findCashRows();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from Wallet w join fetch w.asset where w.user.id = :userId and w.type = :type")
    List<Wallet> lockByUserAndType(@Param("userId") UUID userId, @Param("type") String type);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from Wallet w join fetch w.asset where w.user.id = :userId "
            + "and w.asset.id = :assetId and w.type = :type")
    Optional<Wallet> lockByUserAndAsset(@Param("userId") UUID userId,
                                        @Param("assetId") UUID assetId,
                                        @Param("type") String type);

    void deleteByUser_Id(UUID userId);
}
