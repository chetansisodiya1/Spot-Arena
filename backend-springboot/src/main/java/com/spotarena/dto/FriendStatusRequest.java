package com.spotarena.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class FriendStatusRequest {
    @NotBlank
    @Pattern(regexp = "ACCEPTED|DECLINED")
    public String status;
}
