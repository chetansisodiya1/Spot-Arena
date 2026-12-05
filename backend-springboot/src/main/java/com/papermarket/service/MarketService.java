package com.papermarket.service;

import com.papermarket.common.MarketListener;
import com.papermarket.common.PriceFeed;
import com.papermarket.dto.Views;

import java.util.List;

public interface MarketService extends PriceFeed {
    void init();

    void destroy();

    void ensureDetail(String symbol);

    void addListener(MarketListener listener);

    void removeListener(MarketListener listener);

    List<Views.Ticker> getAllTickers();

    Views.DepthView getDepth(String symbol);

    List<Views.TradeView> getTrades(String symbol);

    List<Views.Candle> getCandles(String symbol, String interval);
}
