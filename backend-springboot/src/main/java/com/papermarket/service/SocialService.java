package com.papermarket.service;

import com.papermarket.dto.TransferRequest;
import com.papermarket.dto.Views;

import java.util.List;
import java.util.UUID;

public interface SocialService {
    List<Views.FriendView> listFriends(UUID userId);

    Views.FriendView addFriend(UUID userId, String identifier);

    void setFriendStatus(UUID userId, UUID friendshipId, String status);

    void removeFriend(UUID userId, UUID friendshipId);

    Views.TransferView sendTransfer(UUID senderId, TransferRequest input);

    List<Views.TransferView> listTransfers(UUID userId);
}
