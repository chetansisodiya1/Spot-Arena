package com.papermarket.service;

import com.papermarket.dto.CreateOrderRequest;
import com.papermarket.dto.Views;


import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface TradingService {
    Views.FillReceipt placeOrder(UUID userId, CreateOrderRequest dto);

    List<Views.OpenOrderView> getOpenOrders(UUID userId);

    Map<String, Object> cancelOrder(UUID userId, UUID orderId);

    Views.PortfolioView getPortfolio(UUID userId);

    List<Views.FillView> getHistory(UUID userId, int limit, int offset);

    void reset(UUID userId);

    Views.ConvertQuote quoteConvert(String from, String to, BigDecimal amount);

    Views.ConvertReceipt convert(UUID userId, String from, String to, BigDecimal amount);
}
