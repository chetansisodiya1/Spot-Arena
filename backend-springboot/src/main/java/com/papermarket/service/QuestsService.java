package com.papermarket.service;

import com.papermarket.dto.Views;

import java.util.UUID;

public interface QuestsService {
    Views.QuestBoardView board(UUID userId);

    Views.QuestClaimView claim(UUID userId, String questId);
}
