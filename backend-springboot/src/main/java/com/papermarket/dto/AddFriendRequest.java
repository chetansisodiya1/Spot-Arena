package com.papermarket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AddFriendRequest {
    @NotBlank
    @Size(min = 1, max = 100)
    public String identifier;
}
