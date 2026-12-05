package com.papermarket.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class AlertTrigger {
    private AlertTrigger() {
    }

    /**
     * ABOVE/BELOW compare the mark with a target price. PCT_CHANGE treats the target as a
     * percentage and fires when the mark has moved that far, either way, from the reference price.
     */
    public static boolean isHit(String condition, BigDecimal mark, BigDecimal target, BigDecimal referencePrice) {
        if ("ABOVE".equals(condition)) {
            return mark.compareTo(target) >= 0;
        }
        if ("BELOW".equals(condition)) {
            return mark.compareTo(target) <= 0;
        }
        if ("PCT_CHANGE".equals(condition)) {
            if (referencePrice == null || referencePrice.signum() <= 0 || target.signum() <= 0) {
                return false;
            }
            BigDecimal move = mark.subtract(referencePrice).abs()
                    .divide(referencePrice, 18, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100));
            return move.compareTo(target) >= 0;
        }
        return false;
    }
}
