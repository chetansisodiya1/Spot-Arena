package com.papermarket.common;

import com.papermarket.dto.Views;


import java.util.Map;

public interface PriceFeed {
    Views.Ticker getTicker(String symbol);

    double getPrice(String symbol);

    String normalizeSymbol(String symbol);

    Map<String, Object> getStatus();
}
