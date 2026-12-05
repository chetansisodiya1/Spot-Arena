package com.papermarket.util;

import java.math.BigDecimal;
import java.util.List;

public final class Coins {
    public record Coin(String symbol, String display, String name, String coinGeckoId, int decimals) {
    }

    public static final List<Coin> COINS = List.of(
            new Coin("BTCUSDT", "BTC", "Bitcoin", "bitcoin", 8),
            new Coin("ETHUSDT", "ETH", "Ethereum", "ethereum", 8),
            new Coin("SOLUSDT", "SOL", "Solana", "solana", 8),
            new Coin("BNBUSDT", "BNB", "BNB", "binancecoin", 8),
            new Coin("XRPUSDT", "XRP", "XRP", "ripple", 6),
            new Coin("DOGEUSDT", "DOGE", "Dogecoin", "dogecoin", 8),
            new Coin("ADAUSDT", "ADA", "Cardano", "cardano", 6),
            new Coin("AVAXUSDT", "AVAX", "Avalanche", "avalanche-2", 8));

    private Coins() {
    }

    public static Coin bySymbol(String symbol) {
        return COINS.stream().filter(c -> c.symbol().equalsIgnoreCase(symbol)).findFirst().orElse(null);
    }
}
