package com.papermarket.controller;

import com.papermarket.security.SecurityAttributes;
import com.papermarket.dto.CreateTagRequest;
import com.papermarket.service.TagsService;
import com.papermarket.dto.Views;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tags")
public class TagsController {
    private final TagsService tags;

    public TagsController(TagsService tags) {
        this.tags = tags;
    }

    @GetMapping
    public List<Views.StrategyTagView> list(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        return tags.list(UUID.fromString(user.id()));
    }

    @GetMapping("/stats")
    public List<Views.TagStatsView> stats(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        return tags.stats(UUID.fromString(user.id()));
    }

    @PostMapping
    public Views.StrategyTagView create(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                        @Valid @RequestBody CreateTagRequest request) {
        return tags.create(UUID.fromString(user.id()), request.name, request.color);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> remove(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                      @PathVariable String id) {
        tags.remove(UUID.fromString(user.id()), UUID.fromString(id));
        return Map.of("ok", true);
    }
}
