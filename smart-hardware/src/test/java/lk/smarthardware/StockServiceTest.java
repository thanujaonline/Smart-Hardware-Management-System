package lk.smarthardware;
import lk.smarthardware.model.*;
import lk.smarthardware.repository.ProductRepository;
import lk.smarthardware.service.StockService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest @Transactional
class StockServiceTest {
    @Autowired StockService service; @Autowired ProductRepository repo;
    private Product newProduct() {
        var p = new Product(); p.setName("Test pipe"); p.setBarcode("T-" + System.nanoTime());
        p.setBaseUnit(Unit.METER); p.setPackName("Roll"); p.setPackSize(new BigDecimal("50"));
        p.setReorderLevel(new BigDecimal("100")); return repo.save(p);
    }
    @Test void packsConvertToBaseUnits() {
        var p = newProduct(); service.receive(p.getId(), new BigDecimal("2"), true, "t", "tester");
        assertEquals(0, new BigDecimal("100").compareTo(repo.findById(p.getId()).get().getQuantity()));
    }
    @Test void cannotIssueMoreThanStock() {
        var p = newProduct(); service.receive(p.getId(), new BigDecimal("10"), false, "t", "tester");
        assertThrows(IllegalArgumentException.class, () -> service.issue(p.getId(), new BigDecimal("11"), "t", "tester"));
    }
    @Test void lowStockAppearsInReorderSuggestions() {
        var p = newProduct(); service.receive(p.getId(), new BigDecimal("10"), false, "t", "tester");
        assertTrue(service.suggestions().stream().anyMatch(s -> s.product().getId().equals(p.getId())));
    }
}
