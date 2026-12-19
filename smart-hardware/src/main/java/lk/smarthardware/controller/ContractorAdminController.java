package lk.smarthardware.controller;
import jakarta.validation.Valid;
import lk.smarthardware.model.Contractor;
import lk.smarthardware.repository.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
@Controller @RequestMapping("/admin/contractors")
public class ContractorAdminController {
    private final ContractorRepository repo; private final CreditEntryRepository entries; private final lk.smarthardware.service.CreditService credit;
    public ContractorAdminController(ContractorRepository r, CreditEntryRepository e, lk.smarthardware.service.CreditService s) { repo = r; entries = e; credit = s; }
    @GetMapping public String list(Model m) { var all = repo.findAll(); m.addAttribute("contractors", all);
        m.addAttribute("overdue", all.stream().filter(x -> credit.isOverdue(x.getId())).map(Contractor::getId).collect(java.util.stream.Collectors.toSet())); return "admin/contractors"; }
    @GetMapping("/new") public String create(Model m) { m.addAttribute("contractor", new Contractor()); return "admin/contractor-form"; }
    @GetMapping("/{id}/edit") public String edit(@PathVariable Long id, Model m) { m.addAttribute("contractor", repo.findById(id).orElseThrow()); return "admin/contractor-form"; }
    @PostMapping("/save") public String save(@Valid @ModelAttribute("contractor") Contractor c, BindingResult br, RedirectAttributes ra) {
        if (br.hasErrors()) return "admin/contractor-form";
        if (c.getId() != null) c.setBalance(repo.findById(c.getId()).orElseThrow().getBalance());   // balance changes only via ledger
        repo.save(c); ra.addFlashAttribute("msg", "Contractor saved"); return "redirect:/admin/contractors"; }
    @PostMapping("/{id}/delete") public String delete(@PathVariable Long id, RedirectAttributes ra) {
        if (!entries.findByContractorIdOrderByCreatedAtDesc(id).isEmpty()) ra.addFlashAttribute("error", "Contractor has credit history. Disable the account instead.");
        else { repo.deleteById(id); ra.addFlashAttribute("msg", "Deleted"); }
        return "redirect:/admin/contractors"; }
    @PostMapping("/{id}/toggle") public String toggle(@PathVariable Long id) {
        var c = repo.findById(id).orElseThrow(); c.setActive(!c.isActive()); repo.save(c); return "redirect:/admin/contractors"; }
}
