package com.papermarket.controller;

import com.papermarket.dto.AddFriendRequest;
import com.papermarket.security.SecurityAttributes;
import com.papermarket.dto.FriendStatusRequest;
import com.papermarket.service.SocialService;
import com.papermarket.dto.TransferRequest;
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
@RequestMapping("/api/v1/social")
public class SocialController {
    private final SocialService social;

    public SocialController(SocialService social) {
        this.social = social;
    }

    @GetMapping("/friends")
    public List<Views.FriendView> friends(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        return social.listFriends(UUID.fromString(user.id()));
    }

    @PostMapping("/friends")
    public Views.FriendView addFriend(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                      @Valid @RequestBody AddFriendRequest request) {
        return social.addFriend(UUID.fromString(user.id()), request.identifier);
    }

    @PostMapping("/friends/{id}/status")
    public Map<String, Object> setStatus(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                         @PathVariable String id,
                                         @Valid @RequestBody FriendStatusRequest request) {
        social.setFriendStatus(UUID.fromString(user.id()), UUID.fromString(id), request.status);
        return Map.of("ok", true);
    }

    @DeleteMapping("/friends/{id}")
    public Map<String, Object> removeFriend(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                            @PathVariable String id) {
        social.removeFriend(UUID.fromString(user.id()), UUID.fromString(id));
        return Map.of("ok", true);
    }

    @GetMapping("/transfers")
    public List<Views.TransferView> transfers(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        return social.listTransfers(UUID.fromString(user.id()));
    }

    @PostMapping("/transfers")
    public Views.TransferView send(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                   @Valid @RequestBody TransferRequest request) {
        return social.sendTransfer(UUID.fromString(user.id()), request);
    }
}
