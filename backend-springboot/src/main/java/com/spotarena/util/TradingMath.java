package com.spotarena.util;


import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public final class TradingMath {
    public static final BigDecimal FEE_RATE = BigDecimal.ZERO;
    public static final BigDecimal MAINTENANCE_RATE = BigDecimal.valueOf(Constants.MAINTENANCE_RATE);
    private static final BigDecimal MAX_BPS = BigDecimal.valueOf(50);
    private static final BigDecimal BPS_DIVISOR = BigDecimal.valueOf(100);
    private static final BigDecimal PARTIAL_THRESHOLD = BigDecimal.valueOf(500);
    private static final int MAX_PARTS = 5;
    private static final BigDecimal TEN_THOUSAND = BigDecimal.valueOf(10_000);
    /** Float-to-decimal rounding noise: 1e-12 relative, never less than 1e-12 absolute. */
    private static final BigDecimal ROUNDING_TOLERANCE = new BigDecimal("0.000000000001");

    private TradingMath() {
    }

    public static BigDecimal notional(BigDecimal quantity, BigDecimal price) {
        return quantity.multiply(price);
    }

    public static BigDecimal feeFor(BigDecimal notionalValue) {
        return notionalValue.multiply(FEE_RATE);
    }

    public static BigDecimal convertFee(BigDecimal valueUsd) {
        return Constants.convertFeeUsd(valueUsd);
    }

    public static BigDecimal unrealizedPnl(BigDecimal entry, BigDecimal mark,
                                           BigDecimal quantity, String direction) {
        BigDecimal diff = "SHORT".equals(direction) ? entry.subtract(mark) : mark.subtract(entry);
        return diff.multiply(quantity);
    }

    public static BigDecimal realizePnl(BigDecimal entry, BigDecimal exitPrice,
                                        BigDecimal quantity, String direction) {
        return unrealizedPnl(entry, exitPrice, quantity, direction);
    }

    public static BigDecimal liquidationPrice(BigDecimal entry, BigDecimal leverage, String direction) {
        if (leverage.compareTo(BigDecimal.ONE) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal base = Maths.div(BigDecimal.ONE, leverage);
        if ("SHORT".equals(direction)) {
            return entry.multiply(BigDecimal.ONE.add(base).subtract(MAINTENANCE_RATE));
        }
        return entry.multiply(BigDecimal.ONE.subtract(base).add(MAINTENANCE_RATE));
    }

    public static BigDecimal weightedAverage(BigDecimal oldQuantity, BigDecimal oldAverage,
                                             BigDecimal newQuantity, BigDecimal newPrice) {
        BigDecimal total = oldQuantity.add(newQuantity);
        if (total.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return Maths.div(oldQuantity.multiply(oldAverage).add(newQuantity.multiply(newPrice)), total);
    }

    public static BigDecimal slippageBps(BigDecimal notionalUsd) {
        return Maths.min(MAX_BPS, Maths.div(notionalUsd, BPS_DIVISOR));
    }

    /**
     * True when a client-sent amount fits the available balance. The API speaks doubles while
     * balances are exact decimals, so e.g. 187.999999999999998953 arrives as 188; allow that tiny
     * rounding overshoot so "Max" / "Sell all" does not fail.
     */
    public static boolean withinBalance(BigDecimal requested, BigDecimal available) {
        if (requested == null || available == null) {
            return false;
        }
        if (requested.compareTo(available) <= 0) {
            return true;
        }
        if (available.signum() <= 0) {
            return false;
        }
        BigDecimal tolerance = available.abs().multiply(ROUNDING_TOLERANCE).max(ROUNDING_TOLERANCE);
        return requested.subtract(available).compareTo(tolerance) <= 0;
    }

    public static BigDecimal executionPrice(BigDecimal mark, String side, BigDecimal notionalUsd) {
        BigDecimal rate = Maths.div(slippageBps(notionalUsd), TEN_THOUSAND);
        return "buy".equals(side)
                ? mark.multiply(rate.add(BigDecimal.ONE))
                : mark.multiply(BigDecimal.ONE.subtract(rate));
    }

    public static List<SimulatedFill> simulateFills(BigDecimal mark, String side,
                                                    BigDecimal quantity, BigDecimal notionalUsd) {
        BigDecimal target = executionPrice(mark, side, notionalUsd);
        BigDecimal rawCount = Maths.max(BigDecimal.ONE,
                notionalUsd.divide(PARTIAL_THRESHOLD, 0, RoundingMode.FLOOR));
        int count = Maths.min(BigDecimal.valueOf(MAX_PARTS), rawCount).intValue();
        BigDecimal per = Maths.div(quantity, count);
        BigDecimal spread = Maths.div(Maths.div(slippageBps(notionalUsd), TEN_THOUSAND),
                BigDecimal.valueOf(count));
        BigDecimal middle = BigDecimal.valueOf(count - 1)
                .divide(BigDecimal.valueOf(2), 20, RoundingMode.HALF_UP);

        List<SimulatedFill> fills = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            BigDecimal offset = BigDecimal.valueOf(index).subtract(middle).multiply(spread);
            boolean last = index == count - 1;
            BigDecimal fillQty = last ? quantity.subtract(per.multiply(BigDecimal.valueOf(index))) : per;
            BigDecimal price = "buy".equals(side) ? target.add(offset) : target.subtract(offset);
            fills.add(new SimulatedFill(fillQty, price));
        }
        return fills;
    }

    public record SimulatedFill(BigDecimal quantity, BigDecimal price) {
    }
}
