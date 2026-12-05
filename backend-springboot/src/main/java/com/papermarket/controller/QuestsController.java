package com.papermarket.controller;

import com.papermarket.security.SecurityAttributes;
import com.papermarket.service.QuestsService;
import com.papermarket.dto.Views;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/quests")
public class QuestsController {
    private final QuestsService quests;

    public QuestsController(QuestsService quests) {
        this.quests = quests;
    }

    @GetMapping
    public Views.QuestBoardView board(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        return quests.board(UUID.fromString(user.id()));
    }

    @PostMapping("/{id}/claim")
    public Views.QuestClaimView claim(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                      @PathVariable String id) {
        return quests.claim(UUID.fromString(user.id()), id);
    }
}
