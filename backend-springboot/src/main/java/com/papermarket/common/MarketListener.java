package com.papermarket.common;

import com.papermarket.entity.Candle;
import com.papermarket.dto.Views;


import java.util.List;

public interface MarketListener {
    void onTicker(Views.Ticker ticker);

    default void onStatus(Object status) {
    }

    default void onDepth(Views.DepthView depth) {
    }

    default void onTrade(Views.TradeView trade) {
    }

    default void onCandle(String symbol, Views.Candle candle) {
    }
}
