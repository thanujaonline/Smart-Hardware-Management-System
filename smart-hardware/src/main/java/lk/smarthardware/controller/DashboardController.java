package lk.smarthardware.controller;
import lk.smarthardware.service.ReportService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
@Controller
public class DashboardController {
    private final ReportService reports;
    public DashboardController(ReportService r) { reports = r; }
    @GetMapping("/admin/dashboard") public String dash(@RequestParam(defaultValue = "30") int days, Model m) {
        m.addAttribute("r", reports.profit(days)); return "admin/dashboard"; }
}
