package lk.smarthardware.controller;
import jakarta.validation.Valid;
import lk.smarthardware.model.*;
import lk.smarthardware.repository.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.time.LocalDate;
@Controller @RequestMapping("/admin/suppliers")
public class SupplierAdminController {
    private final AppUserRepository users; private final org.springframework.security.crypto.password.PasswordEncoder enc;
    private final SupplierRepository suppliers; private final SupplierInvoiceRepository invoices; private final SupplierRequestRepository requests;
    public SupplierAdminController(SupplierRepository s, SupplierInvoiceRepository i, SupplierRequestRepository r, AppUserRepository u, org.springframework.security.crypto.password.PasswordEncoder e) { users = u; enc = e; suppliers = s; invoices = i; requests = r; }
    @GetMapping public String list(Model m) { m.addAttribute("suppliers", suppliers.findAll()); return "admin/suppliers"; }
    @GetMapping("/new") public String create(Model m) { m.addAttribute("supplier", new Supplier()); return "admin/supplier-form"; }
    @GetMapping("/{id}/edit") public String edit(@PathVariable Long id, Model m) { m.addAttribute("supplier", suppliers.findById(id).orElseThrow()); return "admin/supplier-form"; }
    @PostMapping("/save") public String save(@Valid @ModelAttribute("supplier") Supplier s, BindingResult br,
                                             @RequestParam(required = false) String loginPassword, RedirectAttributes ra) {
        if (br.hasErrors()) return "admin/supplier-form";
        boolean isNew = s.getId() == null;
        suppliers.save(s);
        String msg = "Supplier saved";
        if (isNew && s.getEmail() != null && !s.getEmail().isBlank() && loginPassword != null && !loginPassword.isBlank()) {
            if (loginPassword.length() < 6) msg += " (login NOT created: password needs 6+ characters)";
            else if (users.existsByEmail(s.getEmail())) msg += " (login NOT created: that email already has an account)";
            else { var u = new AppUser(); u.setFullName(s.getName()); u.setEmail(s.getEmail()); u.setPassword(enc.encode(loginPassword)); u.setRole(Role.SUPPLIER); users.save(u); msg += " and supplier login created"; }
        }
        ra.addFlashAttribute("msg", msg); return "redirect:/admin/suppliers"; }
    @PostMapping("/{id}/delete") public String delete(@PathVariable Long id, RedirectAttributes ra) {
        if (!invoices.findBySupplierIdOrderByInvoiceDateDesc(id).isEmpty() || !requests.findBySupplierIdOrderByCreatedAtDesc(id).isEmpty())
            ra.addFlashAttribute("error", "Supplier has invoices or requests and cannot be deleted");
        else { suppliers.deleteById(id); ra.addFlashAttribute("msg", "Deleted"); }
        return "redirect:/admin/suppliers"; }
    @GetMapping("/{id}") public String detail(@PathVariable Long id, Model m) {
        var inv = invoices.findBySupplierIdOrderByInvoiceDateDesc(id);
        m.addAttribute("s", suppliers.findById(id).orElseThrow()); m.addAttribute("invoices", inv);
        m.addAttribute("owed", inv.stream().map(SupplierInvoice::getOutstanding).reduce(BigDecimal.ZERO, BigDecimal::add));
        m.addAttribute("requests", requests.findBySupplierIdOrderByCreatedAtDesc(id)); return "admin/supplier-detail"; }
    @PostMapping("/{id}/invoices")      // US-08: log invoice + payment terms
    public String addInvoice(@PathVariable Long id, @RequestParam String invoiceNo, @RequestParam BigDecimal amount,
                             @RequestParam(defaultValue = "30") int termDays, RedirectAttributes ra) {
        if (amount.signum() <= 0 || invoiceNo.isBlank() || termDays < 0) ra.addFlashAttribute("error", "Enter an invoice number and a positive amount");
        else { var i = new SupplierInvoice(); i.setSupplier(suppliers.findById(id).orElseThrow()); i.setInvoiceNo(invoiceNo); i.setAmount(amount);
               i.setDueDate(LocalDate.now().plusDays(termDays)); invoices.save(i); ra.addFlashAttribute("msg", "Invoice logged"); }
        return "redirect:/admin/suppliers/" + id; }
    @PostMapping("/invoices/{iid}/pay") public String pay(@PathVariable Long iid, @RequestParam BigDecimal amount, RedirectAttributes ra) {
        var i = invoices.findById(iid).orElseThrow();
        if (amount.signum() <= 0 || amount.compareTo(i.getOutstanding()) > 0) ra.addFlashAttribute("error", "Payment must be between 0 and Rs. " + i.getOutstanding());
        else { i.setPaidAmount(i.getPaidAmount().add(amount)); invoices.save(i); ra.addFlashAttribute("msg", "Payment recorded"); }
        return "redirect:/admin/suppliers/" + i.getSupplier().getId(); }
    @PostMapping("/{id}/requests") public String request(@PathVariable Long id, @RequestParam String productName, @RequestParam String quantityText,
                                                         @RequestParam(required = false) BigDecimal unitPrice, @RequestParam(defaultValue = "SYSTEM") RequestChannel channel,
                                                         @RequestParam(required = false) String note, org.springframework.security.core.Authentication a, RedirectAttributes ra) {
        var r = new SupplierRequest(); r.setSupplier(suppliers.findById(id).orElseThrow()); r.setProductName(productName); r.setQuantityText(quantityText);
        r.setUnitPrice(unitPrice); r.setChannel(channel); r.setNote(note); r.setRequestedBy(a.getName());
        try { r.setQuantity(new BigDecimal(quantityText.trim().split("\\s+")[0])); } catch (RuntimeException ignored) { /* free text such as "200 bags" keeps only the text */ }
        requests.save(r); ra.addFlashAttribute("msg", channel == RequestChannel.PHONE ? "Phone order recorded" : "Delivery request sent"); return "redirect:/admin/suppliers/" + id; }
}
