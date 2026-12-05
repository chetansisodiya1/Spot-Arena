package com.papermarket.util;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.List;

public final class GridMath {
    private GridMath() {
    }

    public static List<BigDecimal> levels(BigDecimal lower, BigDecimal upper, int count) {
        List<BigDecimal> result = new ArrayList<>();
        if (lower.compareTo(upper) >= 0 || count < 2) {
            return result;
        }
        BigDecimal step = upper.subtract(lower).divide(BigDecimal.valueOf(count - 1), MathContext.DECIMAL128);
        for (int index = 0; index < count; index += 1) {
            result.add(lower.add(step.multiply(BigDecimal.valueOf(index))));
        }
        return result;
    }

    public record CounterOrder(String side, int level, BigDecimal price) {
    }

    /**
     * After a grid order fills, the counter order sits one level away:
     * a buy at level i is closed by a sell at level i + 1, and a sell at level i
     * is re-bought at level i - 1. Returns null at the edge of the grid.
     */
    public static CounterOrder counterOrder(String filledSide, int filledLevel, List<BigDecimal> levels) {
        String side = "buy".equals(filledSide) ? "sell" : "buy";
        int level = "buy".equals(filledSide) ? filledLevel + 1 : filledLevel - 1;
        if (level < 0 || level >= levels.size()) {
            return null;
        }
        BigDecimal price = levels.get(level);
        if (price == null || price.signum() <= 0) {
            return null;
        }
        return new CounterOrder(side, level, price);
    }
}
