package com.papermarket.controller;

import com.papermarket.security.SecurityAttributes;
import com.papermarket.dto.Views;
import com.papermarket.service.WatchlistService;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** The user's watchlist: an ordered list of market symbols. */
@RestController
@RequestMapping("/api/v1/watchlist")
public class WatchlistController {
    private final WatchlistService watchlist;

    public WatchlistController(WatchlistService watchlist) {
        this.watchlist = watchlist;
    }

    @GetMapping
    public List<String> list(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        return watchlist.list(UUID.fromString(user.id()));
    }

    @PutMapping("/{symbol}")
    public List<String> add(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                            @PathVariable String symbol) {
        return watchlist.add(UUID.fromString(user.id()), symbol);
    }

    @DeleteMapping("/{symbol}")
    public List<String> remove(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                               @PathVariable String symbol) {
        return watchlist.remove(UUID.fromString(user.id()), symbol);
    }
}
