package com.papermarket.controller;

import com.papermarket.security.SecurityAttributes;
import com.papermarket.dto.StakeRequest;
import com.papermarket.service.StakingService;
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
@RequestMapping("/api/v1/staking")
public class StakingController {
    private final StakingService staking;

    public StakingController(StakingService staking) {
        this.staking = staking;
    }

    @GetMapping
    public List<Views.StakingPositionView> list(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        return staking.list(UUID.fromString(user.id()));
    }

    @PostMapping
    public Views.StakingPositionView stake(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                           @Valid @RequestBody StakeRequest request) {
        return staking.stake(UUID.fromString(user.id()), request.symbol, request.amount);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> unstake(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                       @PathVariable String id) {
        staking.unstake(UUID.fromString(user.id()), UUID.fromString(id));
        return Map.of("ok", true);
    }
}
