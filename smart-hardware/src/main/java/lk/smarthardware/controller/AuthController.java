package lk.smarthardware.controller;
import jakarta.validation.Valid;
import lk.smarthardware.model.*;
import lk.smarthardware.repository.AppUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
@Controller
public class AuthController {
    private final AppUserRepository repo; private final PasswordEncoder enc;
    public AuthController(AppUserRepository r, PasswordEncoder e) { repo = r; enc = e; }
    @GetMapping("/") public String home(org.springframework.security.core.Authentication a) {
        return (a == null || a instanceof org.springframework.security.authentication.AnonymousAuthenticationToken) ? "redirect:/shop" : "redirect:/dashboard"; }
    @GetMapping("/login") public String login() { return "login"; }
    @GetMapping("/dashboard") public String dashboard(org.springframework.security.core.Authentication a) {
        java.util.Set<String> roles = a == null ? java.util.Set.of()
                : a.getAuthorities().stream().map(x -> x.getAuthority()).collect(java.util.stream.Collectors.toSet());
        if (roles.contains("ROLE_ADMIN")) return "redirect:/admin/dashboard";      // each role goes straight to its own page
        if (roles.contains("ROLE_CASHIER")) return "redirect:/pos";
        if (roles.contains("ROLE_STOREKEEPER")) return "redirect:/stock";
        if (roles.contains("ROLE_SUPPLIER")) return "redirect:/supplier";
        if (roles.contains("ROLE_CUSTOMER")) return "redirect:/shop";
        return "dashboard";
    }
    @GetMapping("/register") public String regForm(Model m) { m.addAttribute("user", new AppUser()); return "register"; }
    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("user") AppUser u, BindingResult br) {
        if (repo.existsByEmail(u.getEmail())) br.rejectValue("email", "dup", "Email already registered");
        if (u.getPassword() == null || u.getPassword().length() < 6) br.rejectValue("password", "len", "Min 6 characters");
        if (br.hasErrors()) return "register";
        u.setRole(Role.CUSTOMER);               // public sign-up is ALWAYS customer
        u.setPassword(enc.encode(u.getPassword()));
        repo.save(u);
        return "redirect:/login?registered";
    }
}
