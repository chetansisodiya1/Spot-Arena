package com.papermarket.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class CopyRequest {
    @NotBlank
    public String leaderId;

    @NotNull
    @DecimalMin("1")
    public BigDecimal allocation;
}
