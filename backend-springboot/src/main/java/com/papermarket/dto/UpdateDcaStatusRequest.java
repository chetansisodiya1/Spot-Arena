package com.papermarket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class UpdateDcaStatusRequest {
    @NotBlank
    @Pattern(regexp = "ACTIVE|PAUSED|CANCELLED")
    public String status;
}
