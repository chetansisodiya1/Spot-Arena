package com.papermarket.controller;

import com.papermarket.security.SecurityAttributes;
import com.papermarket.dto.CreateGridRequest;
import com.papermarket.service.GridService;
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
@RequestMapping("/api/v1/grid")
public class GridController {
    private final GridService grid;

    public GridController(GridService grid) {
        this.grid = grid;
    }

    @GetMapping
    public List<Views.GridBotView> list(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        return grid.list(UUID.fromString(user.id()));
    }

    @PostMapping
    public Views.GridBotView create(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                    @Valid @RequestBody CreateGridRequest request) {
        return grid.create(UUID.fromString(user.id()), request);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> stop(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                    @PathVariable String id) {
        grid.stop(UUID.fromString(user.id()), UUID.fromString(id));
        return Map.of("ok", true);
    }
}
