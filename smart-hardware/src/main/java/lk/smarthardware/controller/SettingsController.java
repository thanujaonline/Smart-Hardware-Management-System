package lk.smarthardware.controller;
import lk.smarthardware.repository.AppUserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
@Controller @RequestMapping("/settings")      // any logged-in user
public class SettingsController {
    private final AppUserRepository repo; private final PasswordEncoder enc;
    public SettingsController(AppUserRepository r, PasswordEncoder e) { repo = r; enc = e; }
    @GetMapping public String view(Authentication a, Model m) { m.addAttribute("u", repo.findByEmail(a.getName()).orElseThrow()); return "settings"; }
    @PostMapping("/password")
    public String change(@RequestParam String current, @RequestParam String newPassword, @RequestParam String confirm, Authentication a, RedirectAttributes ra) {
        var u = repo.findByEmail(a.getName()).orElseThrow();
        if (!enc.matches(current, u.getPassword())) ra.addFlashAttribute("error", "Current password is wrong");
        else if (newPassword.length() < 6) ra.addFlashAttribute("error", "New password must be at least 6 characters");
        else if (!newPassword.equals(confirm)) ra.addFlashAttribute("error", "New passwords do not match");
        else { u.setPassword(enc.encode(newPassword)); repo.save(u); ra.addFlashAttribute("msg", "Password changed"); }
        return "redirect:/settings";
    }
}
