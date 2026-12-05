package com.papermarket.service.impl;

import com.papermarket.common.Errors;
import com.papermarket.common.PriceFeed;
import com.papermarket.configuration.AppProperties;
import com.papermarket.dto.TransferRequest;
import com.papermarket.dto.Views;
import com.papermarket.entity.Friendship;
import com.papermarket.entity.InternalTransfer;
import com.papermarket.entity.Position;
import com.papermarket.entity.User;
import com.papermarket.entity.Wallet;
import com.papermarket.repository.AssetRepository;
import com.papermarket.repository.FriendshipRepository;
import com.papermarket.repository.InternalTransferRepository;
import com.papermarket.repository.PositionRepository;
import com.papermarket.repository.UserRepository;
import com.papermarket.repository.WalletRepository;
import com.papermarket.service.EngagementService;
import com.papermarket.service.SocialService;
import com.papermarket.service.WalletService;
import com.papermarket.util.Time;


import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class SocialServiceImpl implements SocialService {
    private final WalletService walletsService;
    private final WalletRepository wallets;
    private final PositionRepository positions;
    private final FriendshipRepository friendships;
    private final InternalTransferRepository transfers;
    private final AssetRepository assets;
    private final UserRepository users;
    private final PriceFeed market;
    private final EngagementService engagement;
    private final AppProperties props;

    public SocialServiceImpl(WalletService walletsService, WalletRepository wallets, PositionRepository positions,
                         FriendshipRepository friendships, InternalTransferRepository transfers,
                         AssetRepository assets, UserRepository users, PriceFeed market,
                         EngagementService engagement, AppProperties props) {
        this.walletsService = walletsService;
        this.wallets = wallets;
        this.positions = positions;
        this.friendships = friendships;
        this.transfers = transfers;
        this.assets = assets;
        this.users = users;
        this.market = market;
        this.engagement = engagement;
        this.props = props;
    }

    @Transactional(readOnly = true)
    public List<Views.FriendView> listFriends(UUID userId) {
        requireSocial();
        List<Views.FriendView> result = new ArrayList<>();
        for (Friendship friendship : friendships.findForUser(userId)) {
            boolean incoming = friendship.addressee.id.equals(userId);
            User other = incoming ? friendship.requester : friendship.addressee;
            result.add(new Views.FriendView(
                    friendship.id.toString(), other.id.toString(), other.username, other.displayName,
                    other.avatarUrl, friendship.status, incoming ? "incoming" : "outgoing"));
        }
        return result;
    }

    @Transactional
    public Views.FriendView addFriend(UUID userId, String identifier) {
        requireSocial();
        User target = findUser(identifier);
        if (target == null) {
            throw Errors.notFound("User not found");
        }
        if (target.id.equals(userId)) {
            throw Errors.validation("You cannot add yourself");
        }
        Friendship existing = friendships.findBetween(userId, target.id).orElse(null);
        if (existing != null) {
            return friendView(existing, target, userId);
        }
        Friendship friendship = new Friendship();
        friendship.requester = users.getReferenceById(userId);
        friendship.addressee = target;
        friendship.status = "PENDING";
        friendship.createdAt = Instant.now();
        friendships.save(friendship);
        return new Views.FriendView(friendship.id.toString(), target.id.toString(), target.username,
                target.displayName, target.avatarUrl, "PENDING", "outgoing");
    }

    @Transactional
    public void setFriendStatus(UUID userId, UUID friendshipId, String status) {
        requireSocial();
        Friendship friendship = friendships.findById(friendshipId).orElse(null);
        if (friendship == null || !friendship.addressee.id.equals(userId)) {
            throw Errors.notFound("Pending friend request not found");
        }
        friendship.status = status;
        friendship.acceptedAt = "ACCEPTED".equals(status) ? Instant.now() : null;
        friendships.save(friendship);
    }

    @Transactional
    public void removeFriend(UUID userId, UUID friendshipId) {
        requireSocial();
        Friendship friendship = friendships.findById(friendshipId).orElse(null);
        if (friendship == null || (!friendship.requester.id.equals(userId)
                && !friendship.addressee.id.equals(userId))) {
            throw Errors.notFound("Friendship not found");
        }
        friendships.delete(friendship);
    }

    @Transactional
    public Views.TransferView sendTransfer(UUID senderId, TransferRequest input) {
        requireSocial();
        User recipient = findUser(input.to);
        if (recipient == null) {
            throw Errors.notFound("Recipient not found");
        }
        if (recipient.id.equals(senderId)) {
            throw Errors.validation("Cannot send to yourself");
        }
        Friendship friend = friendships.findBetween(senderId, recipient.id).orElse(null);
        if (friend == null || !"ACCEPTED".equals(friend.status)) {
            throw Errors.validation("You can only send crypto to accepted friends");
        }
        BigDecimal amount = input.quantity;
        if (amount.signum() <= 0) {
            throw Errors.validation("Amount must be positive");
        }
        UUID assetId = assets.findIdBySymbol(input.symbol)
                .orElseThrow(() -> Errors.validation("Unknown asset " + input.symbol));
        String symbol = input.symbol;

        walletsService.ensureWallets(senderId, List.of(assetId));
        walletsService.ensureWallets(recipient.id, List.of(assetId));

        Wallet senderWallet = wallets.lockByUserAndAsset(senderId, assetId, "SPOT")
                .orElseThrow(() -> Errors.validation("Insufficient balance"));
        if (senderWallet.balance.compareTo(amount) < 0) {
            throw Errors.validation("Insufficient balance");
        }
        Wallet recipientWallet = wallets.lockByUserAndAsset(recipient.id, assetId, "SPOT")
                .orElseThrow(() -> Errors.notFound("Wallet not found"));

        BigDecimal senderAfter = senderWallet.balance.subtract(amount);
        BigDecimal recipientAfter = recipientWallet.balance.add(amount);
        senderWallet.balance = senderAfter;
        senderWallet.updatedAt = Instant.now();
        wallets.save(senderWallet);
        recipientWallet.balance = recipientAfter;
        recipientWallet.updatedAt = Instant.now();
        wallets.save(recipientWallet);

        // Holdings are positions: move the coins between spot positions too, or the sender would
        // still "hold" them and the recipient couldn't see or sell what they received.
        if (!"USDC".equals(symbol)) {
            Position from = positions.lockOpen(senderId, assetId, "SPOT", "OPEN", "LONG").orElse(null);
            if (from == null || from.quantity.compareTo(amount) < 0) {
                throw Errors.validation("You can only send " + symbol + " you hold");
            }
            BigDecimal remaining = from.quantity.subtract(amount);
            if (remaining.compareTo(new BigDecimal("0.000000000000000001")) <= 0) {
                from.quantity = BigDecimal.ZERO;
                from.status = "CLOSED";
                from.closedAt = Instant.now();
                from.closePrice = from.averageEntryPrice;
                from.closeReason = "TRANSFER";
            } else {
                from.quantity = remaining;
            }
            positions.save(from);

            // The recipient's cost basis is the market price when received (sender's cost if no live price).
            double live = market.getPrice(symbol);
            BigDecimal cost = live > 0 ? BigDecimal.valueOf(live) : from.averageEntryPrice;
            Position to = positions.lockOpen(recipient.id, assetId, "SPOT", "OPEN", "LONG").orElse(null);
            if (to != null) {
                BigDecimal qty = to.quantity.add(amount);
                BigDecimal avg = to.quantity.multiply(to.averageEntryPrice).add(amount.multiply(cost))
                        .divide(qty, MathContext.DECIMAL128);
                to.quantity = qty;
                to.averageEntryPrice = avg;
                positions.save(to);
            } else {
                Position created = new Position();
                created.user = users.getReferenceById(recipient.id);
                created.asset = assets.getReferenceById(assetId);
                created.direction = "LONG";
                created.marketType = "SPOT";
                created.quantity = amount;
                created.averageEntryPrice = cost;
                created.collateral = BigDecimal.ZERO;
                created.leverage = BigDecimal.ONE;
                created.status = "OPEN";
                created.openedAt = Instant.now();
                positions.save(created);
            }
        }

        walletsService.addLedger(senderId, senderWallet, assetId, "TRANSFER_OUT", amount.negate(),
                senderAfter, "TRANSFER", null, "To " + recipient.username);
        walletsService.addLedger(recipient.id, recipientWallet, assetId, "TRANSFER_IN", amount,
                recipientAfter, "TRANSFER", null, "From " + senderId.toString().substring(0, 8));

        InternalTransfer transfer = new InternalTransfer();
        transfer.sender = users.getReferenceById(senderId);
        transfer.recipient = recipient;
        transfer.asset = assets.getReferenceById(assetId);
        transfer.quantity = amount;
        transfer.fee = BigDecimal.ZERO;
        transfer.note = input.note;
        transfer.status = "COMPLETED";
        transfer.createdAt = Instant.now();
        transfers.save(transfer);

        engagement.publish(senderId, "TRANSFER",
                Map.of("symbol", symbol, "quantity", amount, "to", recipient.username));

        return new Views.TransferView(transfer.id.toString(), symbol, amount.doubleValue(), 0d,
                transfer.note, Time.iso(transfer.createdAt), recipient.username, "sent");
    }

    @Transactional(readOnly = true)
    public List<Views.TransferView> listTransfers(UUID userId) {
        requireSocial();
        List<Views.TransferView> result = new ArrayList<>();
        for (InternalTransfer transfer : transfers.findForUser(userId)) {
            boolean sent = transfer.sender.id.equals(userId);
            result.add(new Views.TransferView(
                    transfer.id.toString(), transfer.asset.symbol, transfer.quantity.doubleValue(),
                    transfer.fee.doubleValue(), transfer.note, Time.iso(transfer.createdAt),
                    transfer.sender.username, sent ? "sent" : "received"));
        }
        return result;
    }

    private Views.FriendView friendView(Friendship friendship, User target, UUID userId) {
        return new Views.FriendView(
                friendship.id.toString(), target.id.toString(), target.username, target.displayName,
                target.avatarUrl, friendship.status,
                friendship.requester.id.equals(userId) ? "outgoing" : "incoming");
    }

    private User findUser(String identifier) {
        User user = users.findByUsernameIgnoreCase(identifier).orElse(null);
        if (user == null) {
            user = users.findByEmailIgnoreCase(identifier).orElse(null);
        }
        if (user == null) {
            try {
                user = users.findById(UUID.fromString(identifier)).orElse(null);
            } catch (IllegalArgumentException ignored) {
                // Not a UUID.
            }
        }
        return user;
    }

    private void requireSocial() {
        if (!props.getFeatures().isSocial()) {
            throw Errors.notFound("Not Found");
        }
    }
}
