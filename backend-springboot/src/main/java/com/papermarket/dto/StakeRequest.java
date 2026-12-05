package com.papermarket.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class StakeRequest {
    @NotBlank
    public String symbol;

    @NotNull
    @DecimalMin(value = "0.000000000001")
    public BigDecimal amount;
}
