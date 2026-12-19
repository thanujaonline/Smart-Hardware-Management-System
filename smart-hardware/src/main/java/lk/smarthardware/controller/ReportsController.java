package lk.smarthardware.controller;
import lk.smarthardware.model.Sale;
import lk.smarthardware.repository.SaleRepository;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
@Controller @RequestMapping("/admin/reports")      // Admin only
public class ReportsController {
    private final SaleRepository sales;
    public ReportsController(SaleRepository s) { sales = s; }
    private List<Sale> since(int days) { return sales.findByCreatedAtAfterOrderByCreatedAtDesc(days <= 1 ? LocalDate.now().atStartOfDay() : LocalDateTime.now().minusDays(days)); }
    @GetMapping public String view(@RequestParam(defaultValue = "30") int days, Model m) {
        var list = since(days);
        BigDecimal gross = list.stream().map(Sale::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal refunds = list.stream().map(Sale::getRefundedTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        m.addAttribute("sales", list); m.addAttribute("days", days); m.addAttribute("gross", gross); m.addAttribute("refunds", refunds); m.addAttribute("net", gross.subtract(refunds));
        return "admin/reports";
    }
    @GetMapping("/sales.csv") public ResponseEntity<String> csv(@RequestParam(defaultValue = "30") int days) {
        var sb = new StringBuilder("id,date,cashier,payment,total,refunded\n");
        for (var s : since(days)) sb.append(s.getId()).append(',').append(s.getCreatedAt()).append(',').append(s.getCashierEmail()).append(',')
                .append(s.getPaymentMethod()).append(',').append(s.getTotal()).append(',').append(s.getRefundedTotal()).append('\n');
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=sales.csv").contentType(MediaType.parseMediaType("text/csv")).body(sb.toString());
    }
}
