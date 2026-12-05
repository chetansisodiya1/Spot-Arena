package com.papermarket.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public class CreateDcaRequest {
    @NotBlank
    public String symbol;

    @NotNull
    @DecimalMin("1")
    public BigDecimal fiatAmount;

    @NotBlank
    @Pattern(regexp = "DAILY|WEEKLY|MONTHLY")
    public String interval;

    public String tagId;
}
