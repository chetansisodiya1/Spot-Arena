package com.papermarket.controller;

import com.papermarket.security.SecurityAttributes;
import com.papermarket.service.FundingService;
import com.papermarket.dto.Views;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/funding")
public class FundingController {
    private final FundingService funding;

    public FundingController(FundingService funding) {
        this.funding = funding;
    }

    @PostMapping("/run")
    public Map<String, Object> run(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        return Map.of("applied", funding.applyToUser(UUID.fromString(user.id())));
    }
}
