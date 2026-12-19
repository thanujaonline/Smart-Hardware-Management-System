package lk.smarthardware;
import lk.smarthardware.model.*;
import lk.smarthardware.repository.ProductRepository;
import lk.smarthardware.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest @Transactional
class SalesServiceTest {
    @Autowired SalesService sales; @Autowired StockService stock; @Autowired ProductRepository repo; @Autowired ReceiptService receipts;
    private Product pipe() {
        var p = new Product(); p.setName("Test pipe"); p.setBarcode("S-" + System.nanoTime()); p.setBaseUnit(Unit.METER);
        p.setSellingPrice(new BigDecimal("100.00")); p = repo.save(p);
        stock.receive(p.getId(), new BigDecimal("10"), false, "t", "tester"); return p;
    }
    private BigDecimal qty(Product p) { return repo.findById(p.getId()).get().getQuantity(); }
    @Test void fractionalPriceAndChange() {
        var p = pipe();
        var s = sales.checkout("c@x.lk", Map.of(p.getId(), new BigDecimal("2.5")), PaymentMethod.CASH, new BigDecimal("300"), null);
        assertEquals(0, new BigDecimal("250.00").compareTo(s.getTotal()));
        assertEquals(0, new BigDecimal("50").compareTo(s.getChangeGiven()));
        assertEquals(0, new BigDecimal("7.5").compareTo(qty(p)));
    }
    @Test void cashShortIsRejected() {
        var p = pipe();
        assertThrows(IllegalArgumentException.class, () -> sales.checkout("c@x.lk", Map.of(p.getId(), BigDecimal.ONE), PaymentMethod.CASH, new BigDecimal("50"), null));
    }
    @Test void returnRestoresStockAndCannotOverReturn() {
        var p = pipe();
        var s = sales.checkout("c@x.lk", Map.of(p.getId(), new BigDecimal("4")), PaymentMethod.CARD, null, null);
        var itemId = s.getItems().get(0).getId();
        var refund = sales.returnItems(s.getId(), Map.of(itemId, new BigDecimal("1.5")), "c@x.lk");
        assertEquals(0, new BigDecimal("150.00").compareTo(refund));
        assertEquals(0, new BigDecimal("7.5").compareTo(qty(p)));
        assertThrows(IllegalArgumentException.class, () -> sales.returnItems(s.getId(), Map.of(itemId, new BigDecimal("3")), "c@x.lk"));
    }
    @Test void discountLowersTotalAndRefundIsProportional() {
        var p = pipe();
        var s = sales.checkout("c@x.lk", Map.of(p.getId(), new BigDecimal("4")), PaymentMethod.CARD, null, null, null, new BigDecimal("10"));
        assertEquals(0, new BigDecimal("360.00").compareTo(s.getTotal()));
        assertEquals(0, new BigDecimal("40.00").compareTo(s.getDiscountAmount()));
        var refund = sales.returnItems(s.getId(), Map.of(s.getItems().get(0).getId(), BigDecimal.ONE), "c@x.lk", "Damaged goods");
        assertEquals(0, new BigDecimal("90.00").compareTo(refund));
    }
    @Test void receiptIsAPdf() {
        var p = pipe();
        var s = sales.checkout("c@x.lk", Map.of(p.getId(), BigDecimal.ONE), PaymentMethod.CARD, null, null);
        assertEquals("%PDF", new String(receipts.forSale(s), 0, 4));
    }
}
