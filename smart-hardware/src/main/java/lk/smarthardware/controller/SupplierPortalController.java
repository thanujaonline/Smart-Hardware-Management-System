package lk.smarthardware.controller;
import lk.smarthardware.model.*;
import lk.smarthardware.repository.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.LocalDate;
@Controller @RequestMapping("/supplier")     // sees ONLY records of the supplier whose email matches the login
public class SupplierPortalController {
    private final SupplierRepository suppliers; private final SupplierInvoiceRepository invoices; private final SupplierRequestRepository requests;
    public SupplierPortalController(SupplierRepository s, SupplierInvoiceRepository i, SupplierRequestRepository r) { suppliers = s; invoices = i; requests = r; }
    @GetMapping public String portal(@RequestParam(required = false) Long supplierId, Authentication a, Model m) {
        boolean admin = a.getAuthorities().stream().anyMatch(x -> x.getAuthority().equals("ROLE_ADMIN"));
        Supplier s;
        if (admin) {                                     // the shop owner can preview any supplier's portal (read only)
            m.addAttribute("preview", true); m.addAttribute("allSuppliers", suppliers.findAll());
            s = supplierId == null ? null : suppliers.findById(supplierId).orElse(null);
        } else s = suppliers.findByEmailIgnoreCase(a.getName()).orElse(null);
        m.addAttribute("s", s); m.addAttribute("login", a.getName());
        if (s != null) {                                          // only this supplier's own records are ever loaded
            var inv = invoices.findBySupplierIdOrderByInvoiceDateDesc(s.getId()); var reqs = requests.findBySupplierIdOrderByCreatedAtDesc(s.getId());
            m.addAttribute("invoices", inv); m.addAttribute("requests", reqs);
            m.addAttribute("invoiced", inv.stream().map(SupplierInvoice::getAmount).filter(java.util.Objects::nonNull).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
            m.addAttribute("paid", inv.stream().map(SupplierInvoice::getPaidAmount).filter(java.util.Objects::nonNull).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
            m.addAttribute("owed", inv.stream().map(SupplierInvoice::getOutstanding).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
            m.addAttribute("overdueCount", inv.stream().filter(SupplierInvoice::isOverdue).count());
            m.addAttribute("openRequests", reqs.stream().filter(x -> x.getStatus() == RequestStatus.REQUESTED).count());
            m.addAttribute("ordersValue", reqs.stream().map(SupplierRequest::getTotal).filter(java.util.Objects::nonNull).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
        }
        return "supplier/portal"; }
    @PostMapping("/requests/{rid}/confirm")
    public String confirm(@PathVariable Long rid, @RequestParam(required = false) String note,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expectedDate, Authentication a, RedirectAttributes ra) {
        var r = own(rid, a); r.setStatus(RequestStatus.CONFIRMED); r.setSupplierNote(note); r.setExpectedDate(expectedDate); requests.save(r);
        ra.addFlashAttribute("msg", "Request confirmed"); return "redirect:/supplier"; }
    @PostMapping("/requests/{rid}/delivered") public String delivered(@PathVariable Long rid, Authentication a, RedirectAttributes ra) {
        var r = own(rid, a); r.setStatus(RequestStatus.DELIVERED); requests.save(r); ra.addFlashAttribute("msg", "Marked delivered"); return "redirect:/supplier"; }
    private SupplierRequest own(Long rid, Authentication a) {
        var r = requests.findById(rid).orElseThrow(); var s = suppliers.findByEmailIgnoreCase(a.getName()).orElseThrow(() -> new AccessDeniedException("No supplier account"));
        if (!r.getSupplier().getId().equals(s.getId())) throw new AccessDeniedException("Not your request"); return r; }
}
