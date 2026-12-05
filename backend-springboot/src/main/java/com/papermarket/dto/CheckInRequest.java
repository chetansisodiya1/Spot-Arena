package com.papermarket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class CheckInRequest {
    @NotBlank
    @Pattern(regexp = "LOGIN|TRADE|DCA|STAKING|GRID|TRANSFER")
    public String activityType;
}
