package lk.smarthardware.controller;
import jakarta.validation.Valid;
import lk.smarthardware.model.*;
import lk.smarthardware.repository.*;
import lk.smarthardware.service.PhotoStorage;
import lk.smarthardware.service.StockService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.time.LocalDate;
@Controller @RequestMapping("/stock")
public class StockController {
    private final ProductRepository products; private final StockMovementRepository moves; private final StockService service; private final PhotoStorage photos;
    public StockController(ProductRepository p, StockMovementRepository m, StockService s, PhotoStorage ph) { products = p; moves = m; service = s; photos = ph; }
    @ModelAttribute("tomorrow") String tomorrow() { return LocalDate.now().plusDays(1).toString(); }      // expiry date can only be a future date
    @ModelAttribute("units") Unit[] units() { return Unit.values(); }

    @GetMapping public String list(@RequestParam(required = false) String q, @RequestParam(required = false) String cat, Model m) {
        boolean has = q != null && !q.isBlank();
        var all = products.findAll();
        var list = new java.util.ArrayList<>(has ? products.findByNameContainingIgnoreCaseOrBarcodeContaining(q, q) : all);
        if (cat != null && !cat.isBlank()) list.removeIf(p -> !cat.equalsIgnoreCase(p.getCategory()));
        m.addAttribute("products", list); m.addAttribute("q", q); m.addAttribute("cat", cat);
        m.addAttribute("categories", all.stream().map(Product::getCategory).filter(java.util.Objects::nonNull).distinct().sorted().toList());
        // top alert cards: out of stock, low stock, expiring within 30 days
        var alerts = new java.util.ArrayList<java.util.Map<String, String>>();
        var soon = LocalDate.now().plusDays(30);
        var today = LocalDate.now();
        for (var p : all) {
            String qty = p.getQuantity().stripTrailingZeros().toPlainString() + " " + p.getBaseUnit();
            String re = "(reorder: " + p.getReorderLevel().stripTrailingZeros().toPlainString() + ")";
            if (p.getQuantity().signum() <= 0) alerts.add(java.util.Map.of("name", p.getName(), "text", "Out of Stock - " + qty + " " + re, "level", "red"));
            else if (p.getQuantity().compareTo(p.getReorderLevel()) <= 0) alerts.add(java.util.Map.of("name", p.getName(), "text", "Low Stock - " + qty + " " + re, "level", "amber"));
            if (p.getExpiryDate() != null && p.getExpiryDate().isBefore(today))
                alerts.add(java.util.Map.of("name", p.getName(), "text", "EXPIRED on " + p.getExpiryDate() + " - " + qty + " must not be sold", "level", "red"));
            else if (p.getExpiryDate() != null && !p.getExpiryDate().isAfter(soon)) {
                long d = java.time.temporal.ChronoUnit.DAYS.between(today, p.getExpiryDate());
                alerts.add(java.util.Map.of("name", p.getName(), "text", "Expires in " + d + (d == 1 ? " day" : " days") + " (" + p.getExpiryDate() + ") - " + qty, "level", d <= 7 ? "red" : "amber"));
            }
        }
        m.addAttribute("alerts", alerts); m.addAttribute("tracked", all.size());
        // sale velocity (last 30 days of ISSUE movements) per category: fast = sold at least its reorder level
        var since = java.time.LocalDateTime.now().minusDays(30);
        var fast = new java.util.TreeMap<String, BigDecimal>(); var slow = new java.util.TreeMap<String, BigDecimal>();
        for (var p : all) {
            String c = p.getCategory() == null ? "Other" : p.getCategory();
            BigDecimal sold = moves.issuedSince(p.getId(), since); sold = sold == null ? BigDecimal.ZERO : sold.abs();
            fast.putIfAbsent(c, BigDecimal.ZERO); slow.putIfAbsent(c, BigDecimal.ZERO);
            if (sold.compareTo(p.getReorderLevel()) >= 0 && sold.signum() > 0) fast.merge(c, sold, BigDecimal::add); else slow.merge(c, sold, BigDecimal::add);
        }
        var vel = new java.util.ArrayList<java.util.Map<String, Object>>(); BigDecimal max = BigDecimal.ONE;
        for (var c : fast.keySet()) max = max.max(fast.get(c)).max(slow.get(c));
        for (var c : fast.keySet()) vel.add(java.util.Map.of("cat", c, "fast", fast.get(c).stripTrailingZeros().toPlainString(), "slow", slow.get(c).stripTrailingZeros().toPlainString(),
            "fastPct", fast.get(c).multiply(BigDecimal.valueOf(100)).divide(max, 0, java.math.RoundingMode.HALF_UP).intValue(),
            "slowPct", slow.get(c).multiply(BigDecimal.valueOf(100)).divide(max, 0, java.math.RoundingMode.HALF_UP).intValue()));
        m.addAttribute("velocity", vel);
        return "stock/products";
    }
    @GetMapping("/scan") public String scan(@RequestParam String barcode, RedirectAttributes ra) {
        var p = products.findByBarcode(barcode.trim());
        if (p.isPresent()) return "redirect:/stock/" + p.get().getId() + "/move";
        ra.addFlashAttribute("error", "No product with item no. " + barcode + ". You can create it with + New product.");
        return "redirect:/stock";
    }
    @GetMapping("/new") public String create(Model m) { m.addAttribute("product", new Product()); return "stock/product-form"; }
    @GetMapping("/{id}/edit") public String edit(@PathVariable Long id, Model m) {
        m.addAttribute("product", products.findById(id).orElseThrow()); return "stock/product-form"; }
    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("product") Product p, BindingResult br,
                       @RequestParam(value = "photo", required = false) org.springframework.web.multipart.MultipartFile photo,
                       Authentication auth, RedirectAttributes ra) {
        if (p.getId() == null || p.getBarcode() == null || p.getBarcode().isBlank()) p.setBarcode(nextItemNo());     // item number is always created automatically for new products
        else p.setBarcode(p.getBarcode().trim());
        var dup = products.findByBarcode(p.getBarcode());
        if (dup.isPresent() && !dup.get().getId().equals(p.getId())) br.rejectValue("barcode", "dup", "Item No. already used");
        if (p.getExpiryDate() != null && !p.getExpiryDate().isAfter(LocalDate.now())) {          // expiry: future dates only (an unchanged old date is left alone)
            var oldExpiry = p.getId() == null ? null : products.findById(p.getId()).map(Product::getExpiryDate).orElse(null);
            if (!p.getExpiryDate().equals(oldExpiry)) br.rejectValue("expiryDate", "past", "Expiry date must be a future date");
        }
        try { String url = photos.save(photo); if (url != null) p.setImageUrl(url); }
        catch (IllegalArgumentException e) { br.rejectValue("imageUrl", "photo", e.getMessage()); }
        if (p.getPackSize() != null && p.getPackSize().signum() <= 0) br.rejectValue("packSize", "pos", "Must be > 0");
        if (br.hasErrors()) return "stock/product-form";
        boolean admin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (p.getId() != null) {
            var old = products.findById(p.getId()).orElseThrow();
            p.setQuantity(old.getQuantity());                       // quantity only changes via movements
            if (!admin) { p.setCostPrice(old.getCostPrice()); p.setSellingPrice(old.getSellingPrice()); }
        } else p.setQuantity(BigDecimal.ZERO);
        if (!admin && p.getId() == null) { p.setCostPrice(BigDecimal.ZERO); p.setSellingPrice(BigDecimal.ZERO); }
        products.save(p); ra.addFlashAttribute("msg", "Product saved"); return "redirect:/stock";
    }
    /** Next free item number: highest numeric item no. + 1 (starts at 1001). */
    private String nextItemNo() {
        long max = 1000;
        for (var x : products.findAll()) { try { max = Math.max(max, Long.parseLong(x.getBarcode().trim())); } catch (Exception ignored) { } }
        return String.valueOf(max + 1);
    }
    @PostMapping("/{id}/delete") @PreAuthorize("hasRole('ADMIN')")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        if (moves.existsByProductId(id)) ra.addFlashAttribute("error", "Product has stock history and cannot be deleted. Set its stock to 0 instead.");
        else { products.deleteById(id); ra.addFlashAttribute("msg", "Product deleted"); }
        return "redirect:/stock";
    }
    @GetMapping("/{id}/move") public String move(@PathVariable Long id, Model m) {
        m.addAttribute("p", products.findById(id).orElseThrow());
        m.addAttribute("history", moves.findTop10ByProductIdOrderByCreatedAtDesc(id)); return "stock/movement"; }
    @PostMapping("/{id}/receive")
    public String receive(@PathVariable Long id, @RequestParam BigDecimal qty, @RequestParam(defaultValue = "false") boolean inPacks,
                          @RequestParam(required = false) String note, Authentication a, RedirectAttributes ra) {
        return run(id, ra, () -> service.receive(id, qty, inPacks, note, a.getName()), "Stock received"); }
    @PostMapping("/{id}/issue")
    public String issue(@PathVariable Long id, @RequestParam BigDecimal qty, @RequestParam(required = false) String note,
                        Authentication a, RedirectAttributes ra) {
        return run(id, ra, () -> service.issue(id, qty, note, a.getName()), "Stock issued"); }
    @PostMapping("/{id}/adjust")
    public String adjust(@PathVariable Long id, @RequestParam BigDecimal counted, @RequestParam(required = false) String note,
                         Authentication a, RedirectAttributes ra) {
        return run(id, ra, () -> service.adjust(id, counted, note, a.getName()), "Stock count updated"); }
    private String run(Long id, RedirectAttributes ra, Runnable r, String ok) {
        try { r.run(); ra.addFlashAttribute("msg", ok); }
        catch (IllegalArgumentException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/stock/" + id + "/move";
    }
    @GetMapping("/alerts") public String alerts(Model m) {
        var today = LocalDate.now();
        m.addAttribute("suggestions", service.suggestions());
        var expired = new java.util.ArrayList<java.util.Map<String, Object>>(); var expiring = new java.util.ArrayList<java.util.Map<String, Object>>();
        for (var p : products.findByExpiryDateBefore(today)) expired.add(java.util.Map.of("p", p, "days", java.time.temporal.ChronoUnit.DAYS.between(p.getExpiryDate(), today)));
        for (var p : products.findByExpiryDateBetween(today, today.plusDays(30))) expiring.add(java.util.Map.of("p", p, "days", java.time.temporal.ChronoUnit.DAYS.between(today, p.getExpiryDate())));
        expiring.sort(java.util.Comparator.comparing(x -> (Long) x.get("days")));
        m.addAttribute("expired", expired); m.addAttribute("expiring", expiring);
        return "stock/alerts";
    }
}
