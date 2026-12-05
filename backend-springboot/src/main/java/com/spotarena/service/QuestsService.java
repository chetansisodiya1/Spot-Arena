package com.spotarena.service;

import com.spotarena.dto.Views;

import java.util.UUID;

public interface QuestsService {
    Views.QuestBoardView board(UUID userId);

    Views.QuestClaimView claim(UUID userId, String questId);
}
