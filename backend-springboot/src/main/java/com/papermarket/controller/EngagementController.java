package com.papermarket.controller;

import com.papermarket.dto.AlertRequest;
import com.papermarket.security.SecurityAttributes;
import com.papermarket.dto.CopyRequest;
import com.papermarket.service.EngagementService;
import com.papermarket.dto.MarkReadRequest;
import com.papermarket.common.Page;
import com.papermarket.common.Pagination;
import com.papermarket.dto.Views;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/engagement")
public class EngagementController {
    private final EngagementService engagement;

    public EngagementController(EngagementService engagement) {
        this.engagement = engagement;
    }

    @GetMapping("/alerts")
    public List<Views.AlertView> alerts(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        return engagement.listAlerts(UUID.fromString(user.id()));
    }

    @PostMapping("/alerts")
    public Views.AlertView createAlert(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                       @Valid @RequestBody AlertRequest request) {
        return engagement.createAlert(UUID.fromString(user.id()), request);
    }

    @DeleteMapping("/alerts/{id}")
    public Map<String, Object> cancelAlert(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                           @PathVariable String id) {
        engagement.cancelAlert(UUID.fromString(user.id()), UUID.fromString(id));
        return Map.of("ok", true);
    }

    @GetMapping("/notifications")
    public Views.PagedView<Views.NotificationView> notifications(
            @RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
            @RequestParam Map<String, String> query) {
        Pagination pagination = Page.parsePagination(query);
        List<Views.NotificationView> rows = engagement.notifications(
                UUID.fromString(user.id()), pagination.limit(), pagination.offset());
        return paged(rows, pagination);
    }

    @PostMapping("/notifications/read")
    public Map<String, Object> markRead(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                        @RequestBody(required = false) MarkReadRequest body) {
        engagement.markRead(UUID.fromString(user.id()), body == null ? null : body.id);
        return Map.of("ok", true);
    }

    @GetMapping("/activity")
    public List<Views.ActivityView> activity(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        return engagement.activity(UUID.fromString(user.id()));
    }

    @GetMapping("/copy")
    public List<Views.CopyRelationshipView> copyList(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        return engagement.copyList(UUID.fromString(user.id()));
    }

    @PostMapping("/copy")
    public Views.CopyRelationshipView follow(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                             @Valid @RequestBody CopyRequest request) {
        return engagement.follow(UUID.fromString(user.id()), UUID.fromString(request.leaderId),
                request.allocation);
    }

    @DeleteMapping("/copy/{id}")
    public Map<String, Object> stopCopy(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                        @PathVariable String id) {
        engagement.stopCopy(UUID.fromString(user.id()), UUID.fromString(id));
        return Map.of("ok", true);
    }

    @GetMapping("/badges")
    public List<Views.BadgeView> badges(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        return engagement.badges(UUID.fromString(user.id()));
    }

    private static <T> Views.PagedView<T> paged(List<T> rows, Pagination pagination) {
        boolean hasMore = rows.size() > pagination.limit();
        List<T> items = hasMore ? rows.subList(0, pagination.limit()) : rows;
        return new Views.PagedView<>(items, pagination.limit(), pagination.offset(), hasMore);
    }
}
