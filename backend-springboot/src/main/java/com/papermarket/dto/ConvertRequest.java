package com.papermarket.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class ConvertRequest {
    @NotBlank
    @Size(min = 1, max = 20)
    @Pattern(regexp = "[A-Za-z0-9]+")
    private String from;

    @NotBlank
    @Size(min = 1, max = 20)
    @Pattern(regexp = "[A-Za-z0-9]+")
    private String to;

    @NotNull
    @DecimalMin(value = "0", inclusive = false)
    private BigDecimal amount;

    public String getFrom() {
        return from;
    }

    public void setFrom(String from) {
        this.from = from;
    }

    public String getTo() {
        return to;
    }

    public void setTo(String to) {
        this.to = to;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }
}
