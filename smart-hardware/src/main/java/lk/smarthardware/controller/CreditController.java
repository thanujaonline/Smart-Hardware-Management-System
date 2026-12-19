package lk.smarthardware.controller;
import lk.smarthardware.repository.*;
import lk.smarthardware.service.CreditService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
@Controller @RequestMapping("/pos/credit")      // Cashier + Admin (SecurityConfig /pos/**)
public class CreditController {
    private final ContractorRepository contractors; private final CreditEntryRepository entries; private final CreditService credit;
    public CreditController(ContractorRepository c, CreditEntryRepository e, CreditService s) { contractors = c; entries = e; credit = s; }
    @GetMapping public String list(Model m) { var all = contractors.findAll(); m.addAttribute("contractors", all);
        m.addAttribute("overdue", all.stream().filter(x -> credit.isOverdue(x.getId())).map(x -> x.getId()).collect(java.util.stream.Collectors.toSet())); return "pos/credit"; }
    @GetMapping("/{id}") public String detail(@PathVariable Long id, Model m) {
        m.addAttribute("c", contractors.findById(id).orElseThrow()); m.addAttribute("entries", entries.findByContractorIdOrderByCreatedAtDesc(id)); m.addAttribute("overdue", credit.isOverdue(id)); return "pos/credit-detail"; }
    @PostMapping("/{id}/pay") public String pay(@PathVariable Long id, @RequestParam BigDecimal amount, @RequestParam(required = false) String note,
                                                Authentication a, RedirectAttributes ra) {
        try { credit.pay(id, amount, note, a.getName()); ra.addFlashAttribute("msg", "Payment recorded"); }
        catch (IllegalArgumentException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/pos/credit/" + id; }
}
