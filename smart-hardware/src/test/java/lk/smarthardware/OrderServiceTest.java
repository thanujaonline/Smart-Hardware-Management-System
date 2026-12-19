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
class OrderServiceTest {
    @Autowired OrderService orders; @Autowired StockService stock; @Autowired ProductRepository repo;
    private Product pipe() {
        var p = new Product(); p.setName("Test pipe"); p.setBarcode("O-" + System.nanoTime()); p.setBaseUnit(Unit.METER);
        p.setSellingPrice(new BigDecimal("100.00")); p = repo.save(p);
        stock.receive(p.getId(), new BigDecimal("10"), false, "t", "tester"); return p;
    }
    @Test void fractionalOrderCalculatesTotalAndDeductsStock() {
        var p = pipe();
        var o = orders.place("c@x.lk", Map.of(p.getId(), new BigDecimal("2.5")), Fulfilment.PICKUP, null, null);
        assertEquals(0, new BigDecimal("250.00").compareTo(o.getTotal()));
        assertEquals(0, new BigDecimal("7.5").compareTo(repo.findById(p.getId()).get().getQuantity()));
    }
    @Test void cannotOrderMoreThanInStock() {
        var p = pipe();
        assertThrows(IllegalArgumentException.class, () -> orders.place("c@x.lk", Map.of(p.getId(), new BigDecimal("11")), Fulfilment.PICKUP, null, null));
    }
    @Test void statusMovesInOrderAndCancelRestoresStock() {
        var p = pipe();
        var o = orders.place("c@x.lk", Map.of(p.getId(), new BigDecimal("4")), Fulfilment.PICKUP, null, null);
        orders.advance(o.getId()); assertEquals(OrderStatus.PACKED, o.getStatus());
        orders.cancel(o.getId(), "staff", true);
        assertEquals(0, BigDecimal.TEN.compareTo(repo.findById(p.getId()).get().getQuantity()));
    }
}
