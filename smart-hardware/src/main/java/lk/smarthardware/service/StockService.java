package lk.smarthardware.service;
import lk.smarthardware.model.*;
import lk.smarthardware.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.time.LocalDateTime;
import java.util.*;
@Service
public class StockService {
    public record Suggestion(Product product, BigDecimal perDay, BigDecimal daysLeft, BigDecimal orderQty) {}
    private final ProductRepository products; private final StockMovementRepository moves;
    public StockService(ProductRepository p, StockMovementRepository m) { products = p; moves = m; }

    /** US-09 + US-10: receive stock; if inPacks, convert packs -> base units. */
    @Transactional
    public void receive(Long id, BigDecimal qty, boolean inPacks, String note, String user) {
        var p = find(id); positive(qty);
        BigDecimal base = qty;
        if (inPacks) {
            if (p.getPackSize() == null || p.getPackSize().signum() <= 0)
                throw new IllegalArgumentException("This product has no pack size defined");
            base = qty.multiply(p.getPackSize());
        }
        apply(p, base, MovementType.RECEIVE, note, user);
    }
    /** Used by manual issue now, and by the POS / online orders in Epics 3-4. */
    @Transactional
    public void issue(Long id, BigDecimal qty, String note, String user) {
        var p = find(id); positive(qty);
        if (p.getQuantity().compareTo(qty) < 0)
            throw new IllegalArgumentException("Not enough stock. Available: " + p.getQuantity().stripTrailingZeros().toPlainString());
        apply(p, qty.negate(), MovementType.ISSUE, note, user);
    }
    /** Stocktake: set the counted quantity. */
    @Transactional
    public void adjust(Long id, BigDecimal counted, String note, String user) {
        var p = find(id);
        if (counted == null || counted.signum() < 0) throw new IllegalArgumentException("Count cannot be negative");
        apply(p, counted.subtract(p.getQuantity()), MovementType.ADJUST, note, user);
    }
    /** US-11: sales-velocity based reorder suggestions (last 30 days). */
    public List<Suggestion> suggestions() {
        var since = LocalDateTime.now().minusDays(30);
        List<Suggestion> out = new ArrayList<>();
        for (Product p : products.findAll()) {
            BigDecimal sold = Optional.ofNullable(moves.issuedSince(p.getId(), since)).orElse(BigDecimal.ZERO).abs();
            BigDecimal perDay = sold.divide(BigDecimal.valueOf(30), 3, RoundingMode.HALF_UP);
            BigDecimal daysLeft = perDay.signum() == 0 ? null : p.getQuantity().divide(perDay, 1, RoundingMode.HALF_UP);
            boolean low = p.getQuantity().compareTo(p.getReorderLevel()) <= 0;
            boolean soon = daysLeft != null && daysLeft.compareTo(BigDecimal.valueOf(7)) < 0;
            if (low || soon) {
                BigDecimal target = perDay.multiply(BigDecimal.valueOf(21)).max(p.getReorderLevel().multiply(BigDecimal.valueOf(2)));
                BigDecimal order = target.subtract(p.getQuantity()).max(BigDecimal.ZERO).setScale(0, RoundingMode.CEILING);
                out.add(new Suggestion(p, perDay, daysLeft, order));
            }
        }
        return out;
    }
    private Product find(Long id) { return products.findById(id).orElseThrow(() -> new IllegalArgumentException("Product not found")); }
    private void positive(BigDecimal q) { if (q == null || q.signum() <= 0) throw new IllegalArgumentException("Quantity must be greater than 0"); }
    private void apply(Product p, BigDecimal delta, MovementType type, String note, String user) {
        p.setQuantity(p.getQuantity().add(delta)); products.save(p);
        var m = new StockMovement(); m.setProduct(p); m.setType(type); m.setQuantity(delta);
        m.setBalanceAfter(p.getQuantity()); m.setNote(note); m.setPerformedBy(user); moves.save(m);
    }
}
