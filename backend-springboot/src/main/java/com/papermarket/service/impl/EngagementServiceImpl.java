package com.papermarket.service.impl;

import com.papermarket.common.Errors;
import com.papermarket.common.PriceFeed;
import com.papermarket.configuration.AppProperties;
import com.papermarket.dto.AlertRequest;
import com.papermarket.dto.Views;
import com.papermarket.entity.ActivityFeed;
import com.papermarket.entity.Badge;
import com.papermarket.entity.CopyRelationship;
import com.papermarket.entity.Notification;
import com.papermarket.entity.PriceAlert;
import com.papermarket.entity.User;
import com.papermarket.entity.UserBadge;
import com.papermarket.entity.UserBadgeId;
import com.papermarket.repository.ActivityFeedRepository;
import com.papermarket.repository.AssetRepository;
import com.papermarket.repository.BadgeRepository;
import com.papermarket.repository.CopyRelationshipRepository;
import com.papermarket.repository.NotificationRepository;
import com.papermarket.repository.PriceAlertRepository;
import com.papermarket.repository.UserBadgeRepository;
import com.papermarket.repository.UserRepository;
import com.papermarket.service.EngagementService;
import com.papermarket.util.AlertTrigger;
import com.papermarket.util.Time;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class EngagementServiceImpl implements EngagementService {
    private static final Logger log = LoggerFactory.getLogger(EngagementServiceImpl.class);
    private static final Set<String> SOCIAL_BADGES = Set.of("SOCIAL");
    private static final List<BadgeSeed> SEED_BADGES = List.of(
            new BadgeSeed("FIRST_TRADE", "First Trade", "Placed your first paper trade", "\u26A1"),
            new BadgeSeed("HODLER", "Hodler", "Held a position for a day", "\uD83D\uDC8E"),
            new BadgeSeed("DCA", "Automator", "Created a DCA plan", "\uD83D\uDD01"),
            new BadgeSeed("GRID", "Grid Runner", "Started a grid bot", "\u25A6"),
            new BadgeSeed("SOCIAL", "Social Trader", "Sent crypto to a friend", "\uD83E\uDD1D"),
            new BadgeSeed("STREAK7", "On Fire", "Reached a 7-day streak", "\uD83D\uDD25"));

    private final PriceAlertRepository alerts;
    private final NotificationRepository notifications;
    private final ActivityFeedRepository activityFeed;
    private final BadgeRepository badges;
    private final UserBadgeRepository userBadges;
    private final CopyRelationshipRepository copyRelationships;
    private final AssetRepository assets;
    private final UserRepository users;
    private final PriceFeed market;
    private final AppProperties props;
    private final AtomicBoolean checkingAlerts = new AtomicBoolean(false);

    public EngagementServiceImpl(PriceAlertRepository alerts, NotificationRepository notifications,
                             ActivityFeedRepository activityFeed, BadgeRepository badges,
                             UserBadgeRepository userBadges, CopyRelationshipRepository copyRelationships,
                             AssetRepository assets, UserRepository users, PriceFeed market,
                             AppProperties props) {
        this.alerts = alerts;
        this.notifications = notifications;
        this.activityFeed = activityFeed;
        this.badges = badges;
        this.userBadges = userBadges;
        this.copyRelationships = copyRelationships;
        this.assets = assets;
        this.users = users;
        this.market = market;
        this.props = props;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void seedBadges() {
        for (BadgeSeed seed : SEED_BADGES) {
            if (badges.findByCode(seed.code()).isPresent()) {
                continue;
            }
            Badge badge = new Badge();
            badge.code = seed.code();
            badge.name = seed.name();
            badge.description = seed.description();
            badge.icon = seed.icon();
            badges.save(badge);
        }
    }

    @Transactional
    public Views.AlertView createAlert(UUID userId, AlertRequest input) {
        String symbol = market.normalizeSymbol(input.symbol);
        UUID assetId = assets.findIdBySymbol(symbol)
                .orElseThrow(() -> Errors.validation("Unknown asset " + symbol));
        if (input.targetValue.signum() <= 0) {
            throw Errors.validation("Target must be positive");
        }
        Views.Ticker ticker = market.getTicker(symbol);
        Double mark = ticker == null ? null : ticker.price();
        if ("PCT_CHANGE".equals(input.condition) && mark == null) {
            throw Errors.validation("No live price for " + symbol + " yet");
        }

        PriceAlert alert = new PriceAlert();
        alert.user = users.getReferenceById(userId);
        alert.asset = assets.getReferenceById(assetId);
        alert.condition = input.condition;
        alert.targetValue = input.targetValue;
        alert.referencePrice = mark == null ? null : BigDecimal.valueOf(mark);
        alert.status = "ACTIVE";
        alert.createdAt = Instant.now();
        alerts.save(alert);
        return alertView(alert, symbol);
    }

    @Transactional(readOnly = true)
    public List<Views.AlertView> listAlerts(UUID userId) {
        return alerts.findByUser_IdOrderByCreatedAtDesc(userId).stream()
                .map(alert -> alertView(alert, alert.asset.symbol))
                .toList();
    }

    @Transactional
    public void cancelAlert(UUID userId, UUID id) {
        PriceAlert alert = alerts.findByIdAndUser_Id(id, userId)
                .orElseThrow(() -> Errors.notFound("Alert not found"));
        alert.status = "CANCELLED";
        alerts.save(alert);
    }

    @Transactional(readOnly = true)
    public List<Views.NotificationView> notifications(UUID userId, int limit, int offset) {
        return notifications.findByUser_IdOrderByCreatedAtDesc(userId, PageRequest.of(0, offset + limit + 1))
                .stream()
                .skip(offset)
                .map(row -> new Views.NotificationView(
                        row.id.toString(), row.type, row.title, row.body,
                        row.readAt != null, Time.iso(row.createdAt)))
                .toList();
    }

    @Transactional
    public void markRead(UUID userId, String id) {
        if (id != null) {
            notifications.markRead(UUID.fromString(id), userId, Instant.now());
        } else {
            notifications.markAllRead(userId, Instant.now());
        }
    }

    @Transactional
    public void publish(UUID userId, String type, Map<String, Object> data) {
        ActivityFeed feed = new ActivityFeed();
        feed.user = users.getReferenceById(userId);
        feed.type = type;
        feed.data = data == null ? new HashMap<>() : data;
        feed.visibility = "PUBLIC";
        feed.createdAt = Instant.now();
        activityFeed.save(feed);

        Map<String, String> badgeCode = Map.of(
                "TRADE", "FIRST_TRADE", "DCA", "DCA", "GRID", "GRID", "TRANSFER", "SOCIAL");
        if (badgeCode.containsKey(type)) {
            awardBadge(userId, badgeCode.get(type));
        }
    }

    @Transactional(readOnly = true)
    public List<Views.ActivityView> activity(UUID userId) {
        requireSocial();
        return activityFeed.findByVisibilityOrderByCreatedAtDesc("PUBLIC", PageRequest.of(0, 50)).stream()
                .map(row -> new Views.ActivityView(
                        row.id.toString(), row.user.id.toString(), row.user.username, row.type,
                        row.data, Time.iso(row.createdAt)))
                .toList();
    }

    @Transactional
    public Views.CopyRelationshipView follow(UUID userId, UUID leaderId, BigDecimal allocation) {
        requireSocial();
        if (userId.equals(leaderId)) {
            throw Errors.validation("Cannot copy yourself");
        }
        User leader = users.findById(leaderId).orElseThrow(() -> Errors.notFound("Trader not found"));
        if (allocation.signum() <= 0) {
            throw Errors.validation("Allocation must be positive");
        }
        CopyRelationship copy = copyRelationships.findByFollower_IdAndLeader_Id(userId, leaderId)
                .orElseGet(CopyRelationship::new);
        copy.follower = users.getReferenceById(userId);
        copy.leader = leader;
        copy.allocation = allocation;
        copy.status = "ACTIVE";
        copy.stoppedAt = null;
        if (copy.createdAt == null) {
            copy.createdAt = Instant.now();
        }
        copyRelationships.save(copy);
        String name = leader.displayName != null ? leader.displayName : leader.username;
        return new Views.CopyRelationshipView(copy.id.toString(), leaderId.toString(), name,
                allocation.doubleValue(), copy.status);
    }

    @Transactional(readOnly = true)
    public List<Views.CopyRelationshipView> copyList(UUID userId) {
        requireSocial();
        return copyRelationships.findByFollower_IdOrderByCreatedAtDesc(userId).stream()
                .map(copy -> {
                    String name = copy.leader.displayName != null ? copy.leader.displayName : copy.leader.username;
                    return new Views.CopyRelationshipView(copy.id.toString(), copy.leader.id.toString(),
                            name, copy.allocation.doubleValue(), copy.status);
                })
                .toList();
    }

    @Transactional
    public void stopCopy(UUID userId, UUID id) {
        requireSocial();
        CopyRelationship copy = copyRelationships.findByIdAndFollower_Id(id, userId).orElse(null);
        if (copy != null) {
            copy.status = "STOPPED";
            copy.stoppedAt = Instant.now();
            copyRelationships.save(copy);
        }
    }

    @Transactional(readOnly = true)
    public List<Views.BadgeView> badges(UUID userId) {
        List<Badge> all = badges.findAllByOrderByCodeAsc();
        if (!props.getFeatures().isSocial()) {
            all = all.stream().filter(badge -> !SOCIAL_BADGES.contains(badge.code)).toList();
        }
        Map<UUID, Instant> earned = new HashMap<>();
        for (UserBadge badge : userBadges.findByUserId(userId)) {
            earned.put(badge.badgeId, badge.earnedAt);
        }
        return all.stream()
                .map(badge -> new Views.BadgeView(
                        badge.id.toString(), badge.code, badge.name, badge.description, badge.icon,
                        earned.containsKey(badge.id) ? Time.iso(earned.get(badge.id)) : null))
                .toList();
    }

    @Scheduled(fixedDelay = 5_000, initialDelay = 5_000)
    public void checkAlerts() {
        if (!checkingAlerts.compareAndSet(false, true)) {
            return;
        }
        try {
            for (PriceAlert alert : alerts.findByStatusOrderByIdAsc("ACTIVE")) {
                String symbol = alert.asset.symbol;
                Views.Ticker ticker = market.getTicker(symbol);
                if (ticker == null) {
                    continue;
                }
                BigDecimal mark = BigDecimal.valueOf(ticker.price());
                if ("PCT_CHANGE".equals(alert.condition) && alert.referencePrice == null) {
                    // Alerts created before reference prices existed start measuring from now.
                    alerts.setReferenceIfMissing(alert.id, mark);
                    continue;
                }
                if (!AlertTrigger.isHit(alert.condition, mark, alert.targetValue, alert.referencePrice)) {
                    continue;
                }

                // Claim the trigger first so overlapping checks or instances notify once.
                if (alerts.trigger(alert.id, Instant.now()) == 0) {
                    continue;
                }
                String target = alert.targetValue.stripTrailingZeros().toPlainString();
                String title = "PCT_CHANGE".equals(alert.condition)
                        ? symbol + " moved " + target + "%"
                        : symbol + " " + alert.condition.toLowerCase() + " " + target;
                Notification notification = new Notification();
                notification.user = users.getReferenceById(alert.user.id);
                notification.type = "PRICE_ALERT";
                notification.title = title;
                notification.body = "Price is now " + mark;
                notification.data = new HashMap<>(Map.of("alertId", alert.id.toString(), "symbol", symbol));
                notification.createdAt = Instant.now();
                notifications.save(notification);
                log.info("Alert {} triggered for {}", alert.id, symbol);
            }
        } catch (RuntimeException e) {
            log.warn("Alert check failed: {}", e.getMessage());
        } finally {
            checkingAlerts.set(false);
        }
    }

    private void awardBadge(UUID userId, String code) {
        badges.findByCode(code).ifPresent(badge -> {
            UserBadgeId id = new UserBadgeId(userId, badge.id);
            if (!userBadges.existsById(id)) {
                UserBadge earned = new UserBadge();
                earned.userId = userId;
                earned.badgeId = badge.id;
                earned.earnedAt = Instant.now();
                userBadges.save(earned);
            }
        });
    }

    private void requireSocial() {
        if (!props.getFeatures().isSocial()) {
            throw Errors.notFound("Not found");
        }
    }

    private Views.AlertView alertView(PriceAlert alert, String symbol) {
        return new Views.AlertView(
                alert.id.toString(), symbol, alert.condition, alert.targetValue.doubleValue(),
                alert.status, Time.iso(alert.createdAt),
                alert.triggeredAt == null ? null : Time.iso(alert.triggeredAt));
    }

    private record BadgeSeed(String code, String name, String description, String icon) {
    }
}
