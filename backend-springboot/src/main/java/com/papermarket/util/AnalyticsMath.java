package com.papermarket.util;

import com.papermarket.dto.Views;


import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class AnalyticsMath {
    private AnalyticsMath() {
    }

    public record EquityPoint(BigDecimal equity) {
    }

    public record FillLike(String symbol, String side, BigDecimal quantity, BigDecimal price,
                           BigDecimal fee, Instant createdAt) {
    }

    public static Views.PerformanceView performance(List<EquityPoint> equityPoints, List<BigDecimal> realizedPnls,
                                                    int activeDays, int totalDays) {
        List<BigDecimal> values = equityPoints.stream().map(EquityPoint::equity).toList();
        BigDecimal first = values.isEmpty() ? Constants.STARTING_CASH : values.get(0);
        BigDecimal last = values.isEmpty() ? first : values.get(values.size() - 1);
        double totalReturn = first.signum() == 0 ? 0
                : last.subtract(first).divide(first, 18, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100)).doubleValue();

        BigDecimal peak = first;
        BigDecimal maxDrawdown = BigDecimal.ZERO;
        for (BigDecimal value : values) {
            if (value.compareTo(peak) > 0) {
                peak = value;
            }
            BigDecimal drawdown = peak.signum() == 0 ? BigDecimal.ZERO
                    : peak.subtract(value).divide(peak, 18, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100));
            if (drawdown.compareTo(maxDrawdown) > 0) {
                maxDrawdown = drawdown;
            }
        }

        List<BigDecimal> wins = new ArrayList<>();
        List<BigDecimal> losses = new ArrayList<>();
        for (BigDecimal pnl : realizedPnls) {
            if (pnl.signum() > 0) {
                wins.add(pnl);
            } else if (pnl.signum() < 0) {
                losses.add(pnl);
            }
        }
        BigDecimal grossProfit = wins.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal grossLoss = losses.stream().map(BigDecimal::abs).reduce(BigDecimal.ZERO, BigDecimal::add);

        List<BigDecimal> returns = new ArrayList<>();
        for (int index = 1; index < values.size(); index += 1) {
            BigDecimal previous = values.get(index - 1);
            returns.add(previous.signum() == 0 ? BigDecimal.ZERO
                    : values.get(index).subtract(previous).divide(previous, 18, RoundingMode.HALF_UP));
        }
        BigDecimal mean = returns.isEmpty() ? BigDecimal.ZERO
                : returns.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(returns.size()), 18, RoundingMode.HALF_UP);
        BigDecimal variance = BigDecimal.ZERO;
        if (!returns.isEmpty()) {
            BigDecimal sum = BigDecimal.ZERO;
            for (BigDecimal value : returns) {
                BigDecimal diff = value.subtract(mean);
                sum = sum.add(diff.multiply(diff));
            }
            variance = sum.divide(BigDecimal.valueOf(returns.size()), 18, RoundingMode.HALF_UP);
        }
        double sharpe = variance.signum() == 0 ? 0
                : mean.divide(variance.sqrt(MathContext.DECIMAL128), 18, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(Math.sqrt(252))).doubleValue();

        int pnlCount = realizedPnls.size();
        double winRate = pnlCount == 0 ? 0
                : BigDecimal.valueOf(wins.size()).divide(BigDecimal.valueOf(pnlCount), 18, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP).doubleValue();
        double profitFactor = grossLoss.signum() == 0
                ? (grossProfit.signum() > 0 ? 99 : 0)
                : grossProfit.divide(grossLoss, 18, RoundingMode.HALF_UP)
                .setScale(4, RoundingMode.HALF_UP).doubleValue();
        double avgWin = wins.isEmpty() ? 0
                : grossProfit.divide(BigDecimal.valueOf(wins.size()), 18, RoundingMode.HALF_UP)
                .setScale(2, RoundingMode.HALF_UP).doubleValue();
        double avgLoss = losses.isEmpty() ? 0
                : grossLoss.divide(BigDecimal.valueOf(losses.size()), 18, RoundingMode.HALF_UP)
                .setScale(2, RoundingMode.HALF_UP).doubleValue();
        double exposurePct = totalDays == 0 ? 0
                : BigDecimal.valueOf(activeDays).divide(BigDecimal.valueOf(totalDays), 18, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP).doubleValue();

        return new Views.PerformanceView(
                round(totalReturn, 4),
                round(maxDrawdown.doubleValue(), 4),
                winRate,
                profitFactor,
                round(sharpe, 4),
                avgWin,
                avgLoss,
                pnlCount,
                exposurePct);
    }

    public static List<Views.TaxLotView> taxLots(List<FillLike> fills, String method) {
        List<Views.TaxLotView> lots = new ArrayList<>();
        Map<String, List<OpenLot>> open = new HashMap<>();

        for (FillLike fill : fills) {
            BigDecimal quantity = fill.quantity();
            BigDecimal price = fill.price();
            List<OpenLot> queue = open.computeIfAbsent(fill.symbol(), key -> new ArrayList<>());
            if ("BUY".equals(fill.side())) {
                queue.add(new OpenLot(quantity, price, fill.createdAt()));
            } else {
                BigDecimal remaining = quantity;
                while (remaining.signum() > 0 && !queue.isEmpty()) {
                    int index = "LIFO".equals(method) ? queue.size() - 1 : 0;
                    OpenLot lot = queue.get(index);
                    BigDecimal used = lot.quantity.min(remaining);
                    BigDecimal cost = used.multiply(lot.price);
                    BigDecimal proceeds = used.multiply(price)
                            .subtract(fill.fee().multiply(used).divide(quantity, MathContext.DECIMAL128));
                    lots.add(new Views.TaxLotView(
                            fill.symbol(),
                            used.doubleValue(),
                            cost.setScale(2, RoundingMode.HALF_UP).doubleValue(),
                            proceeds.setScale(2, RoundingMode.HALF_UP).doubleValue(),
                            proceeds.subtract(cost).setScale(2, RoundingMode.HALF_UP).doubleValue(),
                            lot.at.toString(),
                            fill.createdAt().toString()));
                    lot.quantity = lot.quantity.subtract(used);
                    remaining = remaining.subtract(used);
                    if (lot.quantity.signum() <= 0) {
                        queue.remove(index);
                    }
                }
            }
        }
        return lots;
    }

    private static double round(double value, int scale) {
        return BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP).doubleValue();
    }

    private static final class OpenLot {
        private BigDecimal quantity;
        private final BigDecimal price;
        private final Instant at;

        private OpenLot(BigDecimal quantity, BigDecimal price, Instant at) {
            this.quantity = quantity;
            this.price = price;
            this.at = at;
        }
    }
}
