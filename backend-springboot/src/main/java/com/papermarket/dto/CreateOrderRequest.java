package com.papermarket.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class CreateOrderRequest {
    @NotBlank
    @Size(min = 2, max = 10)
    public String symbol;

    @NotBlank
    @Pattern(regexp = "buy|sell")
    public String side;

    @NotNull
    @DecimalMin("0.000000000001")
    public BigDecimal quantity;

    @NotBlank
    @Size(min = 1, max = 100)
    public String idempotencyKey;

    @Pattern(regexp = "MARKET|LIMIT|STOP|STOP_LIMIT|TAKE_PROFIT|STOP_LOSS|TRAILING_STOP|OCO")
    public String type;

    @Pattern(regexp = "LONG|SHORT")
    public String direction;

    @DecimalMin("1")
    @DecimalMax("25")
    public BigDecimal leverage;

    @DecimalMin("0.000000000001")
    public BigDecimal limitPrice;

    @DecimalMin("0.000000000001")
    public BigDecimal stopPrice;

    @DecimalMin("0.000000000001")
    public BigDecimal takeProfitPrice;

    @DecimalMin("0.000000000001")
    public BigDecimal stopLossPrice;

    @DecimalMin("0.01")
    public BigDecimal trailPercent;

    public String strategyTagId;

    @Pattern(regexp = "SPOT|MARGIN|PERP")
    public String marketType;

    public String getSymbol() {
        return symbol;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    public String getSide() {
        return side;
    }

    public void setSide(String side) {
        this.side = side;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getDirection() {
        return direction;
    }

    public void setDirection(String direction) {
        this.direction = direction;
    }

    public BigDecimal getLeverage() {
        return leverage;
    }

    public void setLeverage(BigDecimal leverage) {
        this.leverage = leverage;
    }

    public BigDecimal getLimitPrice() {
        return limitPrice;
    }

    public void setLimitPrice(BigDecimal limitPrice) {
        this.limitPrice = limitPrice;
    }

    public BigDecimal getStopPrice() {
        return stopPrice;
    }

    public void setStopPrice(BigDecimal stopPrice) {
        this.stopPrice = stopPrice;
    }

    public BigDecimal getTakeProfitPrice() {
        return takeProfitPrice;
    }

    public void setTakeProfitPrice(BigDecimal takeProfitPrice) {
        this.takeProfitPrice = takeProfitPrice;
    }

    public BigDecimal getStopLossPrice() {
        return stopLossPrice;
    }

    public void setStopLossPrice(BigDecimal stopLossPrice) {
        this.stopLossPrice = stopLossPrice;
    }

    public BigDecimal getTrailPercent() {
        return trailPercent;
    }

    public void setTrailPercent(BigDecimal trailPercent) {
        this.trailPercent = trailPercent;
    }

    public String getStrategyTagId() {
        return strategyTagId;
    }

    public void setStrategyTagId(String strategyTagId) {
        this.strategyTagId = strategyTagId;
    }

    public String getMarketType() {
        return marketType;
    }

    public void setMarketType(String marketType) {
        this.marketType = marketType;
    }
}
