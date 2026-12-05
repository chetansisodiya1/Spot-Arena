package com.papermarket.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class TransferRequest {
    @NotBlank
    @Size(min = 1, max = 100)
    public String to;

    @NotBlank
    @Size(min = 2, max = 10)
    public String symbol;

    @NotNull
    @DecimalMin(value = "0.000000000001")
    public BigDecimal quantity;

    @Size(max = 140)
    public String note;
}
