package lk.smarthardware.service;
import lk.smarthardware.model.Product;
import java.math.BigDecimal;
/** Quantity rules used by the online shop and the counter: bags/pieces = whole numbers, other units = max one decimal place. */
public final class QuantityRules {
    private QuantityRules() {}
    public static BigDecimal check(Product p, BigDecimal qty) {
        if (qty == null || qty.signum() <= 0) throw new IllegalArgumentException("Quantity must be greater than 0");
        int scale = qty.stripTrailingZeros().scale();
        if (p.getBaseUnit().wholeOnly()) {
            if (scale > 0) throw new IllegalArgumentException(p.getName() + " is sold in whole numbers only (1, 2, 3 ...)");
        } else if (scale > 1) {
            throw new IllegalArgumentException(p.getName() + " allows only one decimal place (for example 2.5)");
        }
        return qty;
    }
}
