package lk.smarthardware.controller;
import lk.smarthardware.model.*;
import lk.smarthardware.repository.*;
import lk.smarthardware.service.QuantityRules;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
/** The shop orders stock from a supplier: through the system (shows in the supplier's portal) or by phone call (recorded here). */
@Controller @RequestMapping("/stock/reorder")      // Storekeeper + Admin only (see SecurityConfig /stock/**)
public class ReorderController {
    private final ProductRepository products; private final SupplierRepository suppliers; private final SupplierRequestRepository requests;
    public ReorderController(ProductRepository p, SupplierRepository s, SupplierRequestRepository r) { products = p; suppliers = s; requests = r; }
    @GetMapping public String form(@RequestParam(required = false) Long productId, @RequestParam(required = false) BigDecimal qty, Model m) {
        m.addAttribute("products", products.findAll()); m.addAttribute("suppliers", suppliers.findAll());
        m.addAttribute("sel", productId); m.addAttribute("qty", qty);
        return "stock/reorder";
    }
    @PostMapping public String send(@RequestParam Long productId, @RequestParam Long supplierId, @RequestParam BigDecimal quantity,
                                    @RequestParam BigDecimal unitPrice, @RequestParam RequestChannel channel,
                                    @RequestParam(required = false) String note, Authentication a, RedirectAttributes ra) {
        try {
            var p = products.findById(productId).orElseThrow(() -> new IllegalArgumentException("Product not found"));
            var s = suppliers.findById(supplierId).orElseThrow(() -> new IllegalArgumentException("Choose a supplier"));
            QuantityRules.check(p, quantity);
            if (unitPrice == null || unitPrice.signum() <= 0) throw new IllegalArgumentException("Enter the price per unit");
            var r = new SupplierRequest();
            r.setSupplier(s); r.setProductName(p.getName()); r.setQuantity(quantity); r.setUnitPrice(unitPrice);
            r.setQuantityText(quantity.stripTrailingZeros().toPlainString() + " " + p.getBaseUnit().name().toLowerCase());
            r.setChannel(channel); r.setNote(note); r.setRequestedBy(a.getName());
            requests.save(r);
            ra.addFlashAttribute("msg", channel == RequestChannel.PHONE
                    ? "Phone order for " + p.getName() + " recorded. Call " + s.getName() + (s.getPhone() == null ? "" : " on " + s.getPhone()) + " if you have not yet."
                    : "Reorder request for " + p.getName() + " sent to " + s.getName() + ". They can see it in their supplier portal.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage()); return "redirect:/stock/reorder?productId=" + productId;
        }
        return "redirect:/stock/alerts";
    }
}
