package lk.smarthardware.controller;
import lk.smarthardware.model.*;
import lk.smarthardware.repository.*;
import lk.smarthardware.service.*;
import lombok.*;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.*;
import java.time.*;
import java.util.*;
@Controller @RequestMapping("/pos")      // Cashier + Admin only (SecurityConfig)
public class PosController {
    @Getter @AllArgsConstructor public static class Line { private Product product; private BigDecimal qty; private BigDecimal total; }
    @Getter @AllArgsConstructor public static class QueueRow { private LocalDateTime time; private String kind; private Long id; private String who; private String status; private BigDecimal total; private String next; }
    private final ContractorRepository contractors;
    private final ProductRepository products; private final SaleRepository sales; private final OrderRepository orders;
    private final PosCart cart; private final SalesService salesService; private final OrderService orderService; private final ReceiptService receipts;
    public PosController(ProductRepository p, SaleRepository s, OrderRepository o, PosCart c, SalesService ss, OrderService os, ReceiptService r, ContractorRepository cr) {
        contractors = cr; products = p; sales = s; orders = o; cart = c; salesService = ss; orderService = os; receipts = r; }

    @GetMapping public String pos(@RequestParam(required = false) String q, Model m) {
        List<Line> lines = new ArrayList<>(); BigDecimal total = BigDecimal.ZERO;
        for (var e : cart.getItems().entrySet()) {
            var p = products.findById(e.getKey()).orElse(null); if (p == null) continue;
            var lt = p.getSellingPrice().multiply(e.getValue()).setScale(2, RoundingMode.HALF_UP);
            lines.add(new Line(p, e.getValue(), lt)); total = total.add(lt);
        }
        m.addAttribute("items", products.findAll().stream().filter(x -> x.getSellingPrice() != null && x.getSellingPrice().signum() > 0).sorted(Comparator.comparing(Product::getName)).toList());
        m.addAttribute("billNo", "HW-" + (sales.count() + 1)); m.addAttribute("now", LocalDateTime.now());
        m.addAttribute("lines", lines); m.addAttribute("total", total); m.addAttribute("q", q); m.addAttribute("methods", PaymentMethod.values()); m.addAttribute("minExpiry", java.time.YearMonth.now().plusMonths(1).toString()); m.addAttribute("contractors", contractors.findByActiveTrueOrderByNameAsc());
        return "pos/pos";
    }
    @PostMapping("/add")
    public String add(@RequestParam(required = false) Long productId, @RequestParam(required = false) String barcode,
                      @RequestParam BigDecimal qty, RedirectAttributes ra) {
        try {
            Product p;
            if (productId != null) p = products.findById(productId).orElseThrow(() -> new IllegalArgumentException("Product not found"));
            else if (barcode != null && !barcode.isBlank()) p = products.findByBarcode(barcode.trim()).orElseThrow(() -> new IllegalArgumentException("No product with item no. " + barcode));
            else throw new IllegalArgumentException("Type an item number or pick a product");
            QuantityRules.check(p, qty);         // bags / pieces = whole numbers, other units = one decimal place
            if (p.getSellingPrice() == null || p.getSellingPrice().signum() <= 0) throw new IllegalArgumentException("No price set for " + p.getName());
            var total = cart.getItems().getOrDefault(p.getId(), BigDecimal.ZERO).add(qty);
            if (total.compareTo(p.getQuantity()) > 0) throw new IllegalArgumentException("Only " + p.getQuantity().stripTrailingZeros().toPlainString() + " " + p.getBaseUnit() + " in stock");
            cart.getItems().put(p.getId(), total);
        } catch (IllegalArgumentException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/pos";
    }
    @PostMapping("/remove") public String remove(@RequestParam Long productId) { cart.getItems().remove(productId); return "redirect:/pos"; }
    @PostMapping("/clear") public String clear() { cart.getItems().clear(); return "redirect:/pos"; }
    @PostMapping("/checkout")
    public String checkout(@RequestParam PaymentMethod method, @RequestParam(required = false) BigDecimal amountPaid,
                           @RequestParam(required = false) String customerName, @RequestParam(required = false) Long contractorId,
                           @RequestParam(required = false) BigDecimal discountPercent,
                           @RequestParam(required = false) String cardNumber, @RequestParam(required = false) String cardName,
                           @RequestParam(required = false) String cardExpiry, @RequestParam(required = false) String cardCvv,
                           Authentication a, RedirectAttributes ra) {
        try {
            // card details are checked first (Luhn number, future expiry, CVV); only the last 4 digits are kept
            String last4 = method == PaymentMethod.CARD ? PaymentValidator.validateCard(cardNumber, cardName, cardExpiry, cardCvv) : null;
            var s = salesService.checkout(a.getName(), new LinkedHashMap<>(cart.getItems()), method, amountPaid, customerName, contractorId, discountPercent);
            if (last4 != null) { s.setCardLast4(last4); s = sales.save(s); }
            cart.getItems().clear(); ra.addFlashAttribute("msg", "Sale #" + s.getId() + " completed" + (last4 != null ? " - card ending " + last4 : ""));
            return "redirect:/pos/sales/" + s.getId();
        } catch (IllegalArgumentException e) { ra.addFlashAttribute("error", e.getMessage()); return "redirect:/pos"; }
    }
    @GetMapping("/sales/{id}") public String sale(@PathVariable Long id, Model m) { m.addAttribute("s", sales.findById(id).orElseThrow()); return "pos/sale"; }
    @GetMapping(value = "/sales/{id}/receipt.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> saleReceipt(@PathVariable Long id) { return pdf(receipts.forSale(sales.findById(id).orElseThrow()), "receipt-" + id); }
    @GetMapping(value = "/orders/{id}/receipt.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> orderReceipt(@PathVariable Long id) { return pdf(receipts.forOrder(orders.findById(id).orElseThrow()), "order-" + id); }
    private ResponseEntity<byte[]> pdf(byte[] b, String name) {
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=" + name + ".pdf").contentType(MediaType.APPLICATION_PDF).body(b); }

    @PostMapping("/sales/{id}/return")
    public String doReturn(@PathVariable Long id, @RequestParam List<Long> itemId, @RequestParam List<String> qty, @RequestParam(required = false) String reason, Authentication a, RedirectAttributes ra) {
        try {
            Map<Long, BigDecimal> map = new HashMap<>();
            for (int i = 0; i < itemId.size(); i++) if (i < qty.size() && !qty.get(i).isBlank()) map.put(itemId.get(i), new BigDecimal(qty.get(i).trim()));
            var refund = salesService.returnItems(id, map, a.getName(), reason);
            ra.addFlashAttribute("msg", "Return processed. Refund: LKR " + refund + " (stock restored)");
        } catch (IllegalArgumentException e) { ra.addFlashAttribute("error", e.getMessage()); }   // NumberFormatException is an IllegalArgumentException
        return "redirect:/pos/returns?bill=" + id;
    }
    /** Returns & Refunds tab: look up the original bill by number (HW-841 or 841) and return items from it. */
    @GetMapping("/returns") public String returns(@RequestParam(required = false) String bill, Model m) {
        m.addAttribute("bill", bill);
        if (bill != null && !bill.isBlank()) {
            String digits = bill.replaceAll("\\D", "");
            if (digits.isEmpty()) m.addAttribute("error", "Enter a bill number such as HW-841");
            else { var s = sales.findById(Long.parseLong(digits)); if (s.isPresent()) { m.addAttribute("s", s.get()); m.addAttribute("factor", SalesService.netFactor(s.get())); } else m.addAttribute("error", "No bill found with number " + bill); }
        }
        m.addAttribute("recent", sales.findByCreatedAtAfterOrderByCreatedAtDesc(LocalDate.now().minusDays(30).atStartOfDay()).stream().limit(8).toList());
        return "pos/returns";
    }
    /** US-19: walk-in sales (today) and online orders in one list. */
    @GetMapping("/queue") public String queue(Model m) {
        List<QueueRow> rows = new ArrayList<>();
        for (var o : orders.findByStatusInOrderByCreatedAtAsc(List.of(OrderStatus.PLACED, OrderStatus.PACKED, OrderStatus.READY))) {
            var n = o.getStatus().next();
            rows.add(new QueueRow(o.getCreatedAt(), "ONLINE", o.getId(), o.getCustomerEmail(), o.getStatus().name(), o.getTotal(), n == null ? null : n.name()));
        }
        for (var s : sales.findByCreatedAtAfterOrderByCreatedAtDesc(LocalDate.now().atStartOfDay()))
            rows.add(new QueueRow(s.getCreatedAt(), "WALK-IN", s.getId(), s.getCashierEmail(), s.getRefundedTotal().signum() > 0 ? "HAS RETURNS" : "PAID", s.getTotal(), null));
        rows.sort(Comparator.comparing(QueueRow::getTime).reversed());
        m.addAttribute("rows", rows); return "pos/queue";
    }
    @PostMapping("/queue/{id}/advance") public String advance(@PathVariable Long id, RedirectAttributes ra) {
        try { orderService.advance(id); ra.addFlashAttribute("msg", "Order #" + id + " updated"); }
        catch (IllegalArgumentException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/pos/queue";
    }
}
