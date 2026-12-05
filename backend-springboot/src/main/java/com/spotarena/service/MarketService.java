package com.spotarena.service;

import com.spotarena.common.MarketListener;
import com.spotarena.common.PriceFeed;
import com.spotarena.dto.Views;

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
