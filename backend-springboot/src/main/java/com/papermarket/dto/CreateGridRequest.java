package com.papermarket.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class CreateGridRequest {
    @NotBlank
    public String symbol;

    @NotNull
    public BigDecimal lower;

    @NotNull
    public BigDecimal upper;

    @NotNull
    @Min(2)
    @Max(20)
    public Integer gridCount;

    @NotNull
    @DecimalMin(value = "0.000000000001")
    public BigDecimal amountPerGrid;
}
