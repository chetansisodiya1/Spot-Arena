package com.papermarket.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public class AlertRequest {
    @NotBlank
    public String symbol;

    @NotBlank
    @Pattern(regexp = "ABOVE|BELOW|PCT_CHANGE")
    public String condition;

    @NotNull
    @DecimalMin("0")
    public BigDecimal targetValue;
}
