package lk.smarthardware.config;
import lk.smarthardware.repository.ProductRepository;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
@ControllerAdvice
public class GlobalModel {      // feeds the notification bell in the top bar on every page
    private final ProductRepository products;
    public GlobalModel(ProductRepository p) { products = p; }
    @ModelAttribute("alertCount") public long alertCount() {
        var soon = java.time.LocalDate.now().plusDays(30);
        return products.findAll().stream().filter(p -> p.getQuantity().compareTo(p.getReorderLevel()) <= 0
                || (p.getExpiryDate() != null && !p.getExpiryDate().isAfter(soon))).count(); }
}
