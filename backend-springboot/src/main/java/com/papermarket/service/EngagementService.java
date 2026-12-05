package com.papermarket.service;

import com.papermarket.dto.AlertRequest;
import com.papermarket.dto.Views;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface EngagementService {
    void seedBadges();

    Views.AlertView createAlert(UUID userId, AlertRequest input);

    List<Views.AlertView> listAlerts(UUID userId);

    void cancelAlert(UUID userId, UUID id);

    List<Views.NotificationView> notifications(UUID userId, int limit, int offset);

    void markRead(UUID userId, String id);

    void publish(UUID userId, String type, Map<String, Object> data);

    List<Views.ActivityView> activity(UUID userId);

    Views.CopyRelationshipView follow(UUID userId, UUID leaderId, BigDecimal allocation);

    List<Views.CopyRelationshipView> copyList(UUID userId);

    void stopCopy(UUID userId, UUID id);

    List<Views.BadgeView> badges(UUID userId);

    void checkAlerts();
}
