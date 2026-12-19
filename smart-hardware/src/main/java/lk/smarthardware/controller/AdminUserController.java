package lk.smarthardware.controller;
import jakarta.validation.Valid;
import lk.smarthardware.model.*;
import lk.smarthardware.repository.AppUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
@Controller @RequestMapping("/admin/users")
public class AdminUserController {
    private final AppUserRepository repo; private final PasswordEncoder enc;
    public AdminUserController(AppUserRepository r, PasswordEncoder e) { repo = r; enc = e; }
    @GetMapping public String list(Model m) { m.addAttribute("users", repo.findAll()); return "admin/users"; }
    @GetMapping("/new") public String create(Model m) {
        m.addAttribute("user", new AppUser()); m.addAttribute("roles", Role.values()); return "admin/user-form"; }
    @GetMapping("/{id}/edit") public String edit(@PathVariable Long id, Model m) {
        var u = repo.findById(id).orElseThrow(); u.setPassword("");
        m.addAttribute("user", u); m.addAttribute("roles", Role.values()); return "admin/user-form"; }
    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("user") AppUser u, BindingResult br, Model m) {
        m.addAttribute("roles", Role.values());
        if (u.getId() == null) {
            if (repo.existsByEmail(u.getEmail())) br.rejectValue("email", "dup", "Email already used");
            if (u.getPassword() == null || u.getPassword().length() < 6) br.rejectValue("password", "len", "Min 6 characters");
        }
        if (br.hasErrors()) return "admin/user-form";
        if (u.getId() != null && (u.getPassword() == null || u.getPassword().isBlank()))
            u.setPassword(repo.findById(u.getId()).orElseThrow().getPassword());   // keep old password
        else u.setPassword(enc.encode(u.getPassword()));
        repo.save(u);
        return "redirect:/admin/users";
    }
    @PostMapping("/{id}/toggle") public String toggle(@PathVariable Long id) {
        var u = repo.findById(id).orElseThrow(); u.setEnabled(!u.isEnabled()); repo.save(u); return "redirect:/admin/users"; }
    @PostMapping("/{id}/delete") public String delete(@PathVariable Long id) { repo.deleteById(id); return "redirect:/admin/users"; }
}
