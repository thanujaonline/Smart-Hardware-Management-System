package lk.smarthardware;
import lk.smarthardware.model.*;
import lk.smarthardware.service.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.YearMonth;
import static org.junit.jupiter.api.Assertions.*;

/** Plain unit tests (no Spring, no database): quantity rules and card validation. */
class ValidationRulesTest {
    private Product item(Unit u) { var p = new Product(); p.setName("Test item"); p.setBaseUnit(u); return p; }

    @Test void bagsMustBeWholeNumbers() {
        var bag = item(Unit.BAG);
        assertDoesNotThrow(() -> QuantityRules.check(bag, new BigDecimal("3")));
        assertDoesNotThrow(() -> QuantityRules.check(bag, new BigDecimal("10")));
        assertThrows(IllegalArgumentException.class, () -> QuantityRules.check(bag, new BigDecimal("2.5")));
    }
    @Test void otherUnitsAllowOneDecimalOnly() {
        var pipe = item(Unit.METER);
        assertDoesNotThrow(() -> QuantityRules.check(pipe, new BigDecimal("2.5")));
        assertDoesNotThrow(() -> QuantityRules.check(pipe, new BigDecimal("4")));
        assertThrows(IllegalArgumentException.class, () -> QuantityRules.check(pipe, new BigDecimal("2.55")));
        assertThrows(IllegalArgumentException.class, () -> QuantityRules.check(pipe, BigDecimal.ZERO));
    }
    @Test void futureCardIsAcceptedAndOnlyLast4IsReturned() {
        String expiry = YearMonth.now().plusMonths(2).toString();                        // 2027-xx style (month picker)
        assertEquals("1111", PaymentValidator.validateCard("4111 1111 1111 1111", "A Customer", expiry, "123"));
    }
    @Test void pastOrCurrentExpiryIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> PaymentValidator.validateCard("4111111111111111", "A", YearMonth.now().minusMonths(1).toString(), "123"));
        assertThrows(IllegalArgumentException.class, () -> PaymentValidator.validateCard("4111111111111111", "A", YearMonth.now().toString(), "123"));
    }
    @Test void badNumberOrCvvIsRejected() {
        String ok = YearMonth.now().plusYears(1).toString();
        assertThrows(IllegalArgumentException.class, () -> PaymentValidator.validateCard("4111111111111112", "A", ok, "123"));   // fails Luhn check
        assertThrows(IllegalArgumentException.class, () -> PaymentValidator.validateCard("4111111111111111", "A", ok, "12"));
        assertThrows(IllegalArgumentException.class, () -> PaymentValidator.validateCard("4111111111111111", " ", ok, "123"));
    }
}
