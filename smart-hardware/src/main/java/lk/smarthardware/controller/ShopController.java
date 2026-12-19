package lk.smarthardware.controller;
import lk.smarthardware.model.*;
import lk.smarthardware.repository.*;
import lk.smarthardware.service.*;
import lombok.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.util.*;
@Controller @RequestMapping("/shop")
public class ShopController {
    @Getter @AllArgsConstructor public static class Line { private Product product; private BigDecimal qty; private BigDecimal total; }
    private final ProductRepository products; private final OrderRepository orders; private final Cart cart; private final OrderService service; private final PhotoStorage photos;
    @Value("${shop.bank.name:Sampath Bank}") private String bankName;
    @Value("${shop.bank.account-name:Sasiri Hardware}") private String bankAccountName;
    @Value("${shop.bank.account-no:239200645678}") private String bankAccountNo;
    @Value("${shop.bank.branch:Colombo}") private String bankBranch;
    public ShopController(ProductRepository p, OrderRepository o, Cart c, OrderService s, PhotoStorage ph) { products = p; orders = o; cart = c; service = s; photos = ph; }
    @ModelAttribute("cartCount") int cartCount() { return cart.getItems().size(); }

    @GetMapping public String catalogue(@RequestParam(required = false) String q, @RequestParam(required = false) String category, Model m) {
        var base = (q == null || q.isBlank()) ? products.findAll() : products.findByNameContainingIgnoreCaseOrBarcodeContaining(q, q);
        var priced = base.stream().filter(p -> p.getSellingPrice() != null && p.getSellingPrice().signum() > 0).toList();
        var cats = products.findAll().stream().map(Product::getCategory).filter(c -> c != null && !c.isBlank()).distinct().sorted().toList();
        List<Map<String, String>> tiles = new ArrayList<>();
        for (var c : cats) tiles.add(Map.of("name", c, "image", Product.imageForCategory(c)));
        m.addAttribute("products", (category == null || category.isBlank()) ? priced : priced.stream().filter(p -> category.equalsIgnoreCase(p.getCategory())).toList());
        m.addAttribute("categories", cats); m.addAttribute("tiles", tiles); m.addAttribute("category", category); m.addAttribute("q", q);
        m.addAttribute("home", (q == null || q.isBlank()) && (category == null || category.isBlank()));
        return "shop/catalogue";
    }
    @PostMapping("/cart/add") public String add(@RequestParam Long productId, @RequestParam BigDecimal qty, RedirectAttributes ra) {   // US-14
        try {
            var p = products.findById(productId).orElseThrow(() -> new IllegalArgumentException("Product not found"));
            QuantityRules.check(p, qty);         // bags / pieces = whole numbers, other units = one decimal place
            var total = cart.getItems().getOrDefault(productId, BigDecimal.ZERO).add(qty);
            if (total.compareTo(p.getQuantity()) > 0)
                throw new IllegalArgumentException("Only " + p.getQuantity().stripTrailingZeros().toPlainString() + " " + p.getBaseUnit() + " available");
            cart.getItems().put(productId, total); ra.addFlashAttribute("msg", p.getName() + " added to cart");
        } catch (IllegalArgumentException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/shop";
    }
    private BigDecimal cartTotal() {
        BigDecimal t = BigDecimal.ZERO;
        for (var e : cart.getItems().entrySet()) {
            var p = products.findById(e.getKey()).orElse(null); if (p == null) continue;
            t = t.add(p.getSellingPrice().multiply(e.getValue()).setScale(2, java.math.RoundingMode.HALF_UP));
        }
        return t;
    }
    private BigDecimal fillCart(Model m) {
        List<Line> lines = new ArrayList<>(); BigDecimal total = BigDecimal.ZERO;
        for (var e : cart.getItems().entrySet()) {
            var p = products.findById(e.getKey()).orElse(null); if (p == null) continue;
            var lt = p.getSellingPrice().multiply(e.getValue()).setScale(2, java.math.RoundingMode.HALF_UP);
            lines.add(new Line(p, e.getValue(), lt)); total = total.add(lt);
        }
        m.addAttribute("lines", lines); m.addAttribute("total", total);
        return total;
    }
    @GetMapping("/cart") public String viewCart(Model m) { fillCart(m); return "shop/cart"; }
    @PostMapping("/cart/remove") public String remove(@RequestParam Long productId) { cart.getItems().remove(productId); return "redirect:/shop/cart"; }

    /** Step 2: delivery details + payment method (card / bank transfer / cash on delivery). */
    @GetMapping("/checkout") public String checkoutPage(Model m, RedirectAttributes ra) {
        if (cart.getItems().isEmpty()) { ra.addFlashAttribute("error", "Your cart is empty"); return "redirect:/shop/cart"; }
        prepareCheckout(m); m.addAttribute("pay", OnlinePayment.CARD); m.addAttribute("fulfilmentSel", Fulfilment.DELIVERY);
        return "shop/checkout";
    }
    private void prepareCheckout(Model m) {
        fillCart(m);
        m.addAttribute("fulfilments", Fulfilment.values()); m.addAttribute("payments", OnlinePayment.values());
        m.addAttribute("bank", Map.of("name", bankName, "accountName", bankAccountName, "accountNo", bankAccountNo, "branch", bankBranch));
        m.addAttribute("minExpiry", java.time.YearMonth.now().plusMonths(1).toString());       // card expiry must be a future month
    }
    @PostMapping("/checkout")
    public String checkout(@RequestParam Fulfilment fulfilment, @RequestParam(required = false) String address,
                           @RequestParam(required = false) String phone, @RequestParam(required = false) String note,
                           @RequestParam OnlinePayment payment, @RequestParam(required = false) String cardNumber,
                           @RequestParam(required = false) String cardName, @RequestParam(required = false) String cardExpiry,
                           @RequestParam(required = false) String cardCvv, @RequestParam(required = false) String bankReference,
                           @RequestParam(required = false) String transferBank, @RequestParam(required = false) BigDecimal transferAmount,
                           @RequestParam(value = "slip", required = false) org.springframework.web.multipart.MultipartFile slip,
                           Authentication a, Model m, RedirectAttributes ra) {
        try {
            if (fulfilment == Fulfilment.DELIVERY && (address == null || address.isBlank())) throw new IllegalArgumentException("Delivery address is required");
            if (phone == null || !phone.replaceAll("[\\s-]", "").matches("\\+?\\d{9,13}")) throw new IllegalArgumentException("Enter a valid contact phone number");
            String last4 = null, bankRef = null, slipUrl = null, tBank = null; BigDecimal tAmount = null;
            if (payment == OnlinePayment.CARD) last4 = PaymentValidator.validateCard(cardNumber, cardName, cardExpiry, cardCvv);
            else if (payment == OnlinePayment.BANK_TRANSFER) {
                if (transferBank == null || transferBank.isBlank()) throw new IllegalArgumentException("Enter the bank you transferred from");
                var due = cartTotal();
                if (transferAmount == null || transferAmount.compareTo(due) < 0)
                    throw new IllegalArgumentException("Transfer amount must be at least LKR " + due.toPlainString());
                slipUrl = photos.saveSlip(slip);                 // bank slip is required (JPG, PNG, WEBP or PDF)
                tBank = transferBank.trim(); tAmount = transferAmount;
                bankRef = (bankReference == null || bankReference.isBlank()) ? null : bankReference.trim();
            }
            var o = service.place(a.getName(), new LinkedHashMap<>(cart.getItems()), fulfilment, address, note, payment, last4, bankRef, phone.trim(), tAmount, tBank, slipUrl);
            cart.getItems().clear();
            ra.addFlashAttribute("msg", "Thank you! Order #" + o.getId() + " has been placed.");
            return "redirect:/shop/orders/" + o.getId();
        } catch (IllegalArgumentException e) {
            prepareCheckout(m);                          // show the same page again with the message; card number and CVV are never sent back
            m.addAttribute("error", e.getMessage()); m.addAttribute("pay", payment); m.addAttribute("fulfilmentSel", fulfilment);
            m.addAttribute("addr", address); m.addAttribute("ph", phone); m.addAttribute("nt", note);
            m.addAttribute("cardNameVal", cardName); m.addAttribute("bankRef", bankReference);
            m.addAttribute("tBank", transferBank); m.addAttribute("tAmount", transferAmount);
            return "shop/checkout";
        }
    }
    @GetMapping("/orders") public String myOrders(Authentication a, Model m) {                                        // US-16
        m.addAttribute("orders", orders.findByCustomerEmailOrderByCreatedAtDesc(a.getName())); return "shop/orders"; }
    @GetMapping("/orders/{id}") public String detail(@PathVariable Long id, Authentication a, Model m) {
        var o = orders.findById(id).orElseThrow();
        if (!isStaff(a) && !o.getCustomerEmail().equals(a.getName())) throw new AccessDeniedException("Not your order");
        m.addAttribute("o", o);
        m.addAttribute("bank", Map.of("name", bankName, "accountName", bankAccountName, "accountNo", bankAccountNo, "branch", bankBranch));
        return "shop/order";
    }
    @PostMapping("/orders/{id}/cancel") public String cancel(@PathVariable Long id, Authentication a, RedirectAttributes ra) {
        try { service.cancel(id, a.getName(), false); ra.addFlashAttribute("msg", "Order cancelled"); }
        catch (IllegalArgumentException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/shop/orders/" + id;
    }
    static boolean isStaff(Authentication a) {
        return a.getAuthorities().stream().anyMatch(x -> x.getAuthority().equals("ROLE_ADMIN") || x.getAuthority().equals("ROLE_STOREKEEPER"));
    }
}
