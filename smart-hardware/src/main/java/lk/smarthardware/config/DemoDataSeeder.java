package lk.smarthardware.config;
import lk.smarthardware.model.*;
import lk.smarthardware.repository.ProductRepository;
import lk.smarthardware.service.StockService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
@Component
public class DemoDataSeeder implements CommandLineRunner {      // only runs when there are no products yet
    private final ProductRepository repo; private final StockService stock;
    public DemoDataSeeder(ProductRepository r, StockService s) { repo = r; stock = s; }
    @Override public void run(String... args) {
        if (repo.count() > 0) return;
        add("Portland Cement OPC 42.5", "1001", "Cement", Unit.BAG, 820, 700, 480, 50);
        add("Y16 Deformed Steel Bar", "1002", "Steel", Unit.TON, 9800, 8600, 8, 10);
        add("uPVC Pressure Pipe 110mm", "1003", "Pipes", Unit.METER, 1450, 1200, 320, 50);
        add("Emulsion Paint 4L", "1004", "Paint", Unit.PIECE, 4200, 3500, 18, 10);
        add("River Sand", "1005", "Sand", Unit.TON, 6500, 5200, 12, 15);
        add("Teak Timber Plank 2x4", "1006", "Timber", Unit.METER, 1800, 1400, 0, 20);
        add("Claw Hammer 16oz", "1007", "Tools", Unit.PIECE, 1250, 900, 60, 10);
        add("Corrugated Roofing Sheet 3m", "1008", "Roofing", Unit.PIECE, 3200, 2700, 140, 30);
        add("Hollow Block 6 inch", "1009", "Cement", Unit.PIECE, 145, 110, 900, 200);
        add("Y12 Deformed Steel Bar", "1010", "Steel", Unit.TON, 9600, 8400, 15, 10);
        add("PVC Elbow 110mm", "1011", "Pipes", Unit.PIECE, 380, 260, 200, 40);
        add("Wall Putty 20kg", "1012", "Paint", Unit.BAG, 2600, 2100, 45, 15);
    }
    private void add(String name, String code, String cat, Unit u, int price, int cost, int qty, int reorder) {
        var p = new Product(); p.setName(name); p.setBarcode(code); p.setCategory(cat); p.setBaseUnit(u);
        p.setSellingPrice(BigDecimal.valueOf(price)); p.setCostPrice(BigDecimal.valueOf(cost)); p.setReorderLevel(BigDecimal.valueOf(reorder));
        p = repo.save(p);
        if (qty > 0) stock.receive(p.getId(), BigDecimal.valueOf(qty), false, "Opening stock", "system");
    }
}
