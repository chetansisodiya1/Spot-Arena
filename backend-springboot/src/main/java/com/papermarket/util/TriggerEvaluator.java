package com.papermarket.util;

import java.math.BigDecimal;

/** Pure evaluation of whether an open order should fill at the current mark. */
public final class TriggerEvaluator {
    private TriggerEvaluator() {
    }

    public record Input(String type, String side, BigDecimal mark, BigDecimal limitPrice,
                        BigDecimal stopPrice, BigDecimal trailPrice, BigDecimal trailPercent) {
    }

    public record Result(boolean triggered, BigDecimal executionPrice, BigDecimal nextTrailPrice) {
    }

    public static Result evaluate(Input input) {
        String type = input.type() == null ? "" : input.type();
        BigDecimal mark = input.mark();
        boolean isBuy = "BUY".equalsIgnoreCase(input.side());
        BigDecimal stop = input.stopPrice();
        return switch (type) {
            case "LIMIT" -> {
                BigDecimal limit = input.limitPrice();
                boolean triggered = limit != null && (isBuy ? mark.compareTo(limit) <= 0 : mark.compareTo(limit) >= 0);
                BigDecimal execution = limit == null ? mark
                        : (isBuy ? Maths.min(limit, mark) : Maths.max(limit, mark));
                yield new Result(triggered, execution, null);
            }
            case "STOP" -> new Result(stop != null && (isBuy ? mark.compareTo(stop) >= 0 : mark.compareTo(stop) <= 0),
                    mark, null);
            case "STOP_LIMIT" -> {
                BigDecimal limit = input.limitPrice() == null ? mark : input.limitPrice();
                yield new Result(stop != null && (isBuy ? mark.compareTo(stop) >= 0 : mark.compareTo(stop) <= 0),
                        limit, null);
            }
            case "TAKE_PROFIT" -> new Result(stop != null && (isBuy ? mark.compareTo(stop) <= 0 : mark.compareTo(stop) >= 0),
                    mark, null);
            case "STOP_LOSS" -> new Result(stop != null && (isBuy ? mark.compareTo(stop) >= 0 : mark.compareTo(stop) <= 0),
                    mark, null);
            case "TRAILING_STOP" -> {
                BigDecimal percent = input.trailPercent() == null ? BigDecimal.valueOf(2) : input.trailPercent();
                BigDecimal factor = Maths.div(percent, 100);
                BigDecimal candidate = isBuy
                        ? mark.multiply(factor.add(BigDecimal.ONE))
                        : mark.multiply(BigDecimal.ONE.subtract(factor));
                BigDecimal previous = input.trailPrice();
                BigDecimal effective;
                if (previous == null) {
                    effective = candidate;
                } else {
                    effective = isBuy ? Maths.min(previous, candidate) : Maths.max(previous, candidate);
                }
                boolean triggered = isBuy ? mark.compareTo(effective) >= 0 : mark.compareTo(effective) <= 0;
                yield new Result(triggered, mark, effective);
            }
            default -> new Result(false, mark, null);
        };
    }
}
