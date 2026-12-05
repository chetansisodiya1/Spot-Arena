package com.papermarket.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CheckoutRequest {
    @Min(1)
    @Max(100)
    public int usd;

    @NotBlank
    @Size(max = 100)
    public String idempotencyKey;
}
