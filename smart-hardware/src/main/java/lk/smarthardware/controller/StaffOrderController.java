package lk.smarthardware.controller;
import lk.smarthardware.model.OrderStatus;
import lk.smarthardware.repository.OrderRepository;
import lk.smarthardware.service.OrderService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.List;
@Controller @RequestMapping("/stock/orders")      // Storekeeper + Admin only (see SecurityConfig /stock/**)
public class StaffOrderController {
    private final OrderRepository orders; private final OrderService service;
    public StaffOrderController(OrderRepository o, OrderService s) { orders = o; service = s; }
    @GetMapping public String list(Model m) {
        m.addAttribute("active", orders.findByStatusInOrderByCreatedAtAsc(List.of(OrderStatus.PLACED, OrderStatus.PACKED, OrderStatus.READY)));
        m.addAttribute("recent", orders.findTop15ByStatusInOrderByCreatedAtDesc(List.of(OrderStatus.DELIVERED, OrderStatus.CANCELLED)));
        return "stock/orders";
    }
    @PostMapping("/{id}/advance") public String advance(@PathVariable Long id, RedirectAttributes ra) {
        try { service.advance(id); ra.addFlashAttribute("msg", "Order #" + id + " updated"); }
        catch (IllegalArgumentException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/stock/orders";
    }
    @PostMapping("/{id}/paid") public String paid(@PathVariable Long id, RedirectAttributes ra) {
        try { service.markPaid(id); ra.addFlashAttribute("msg", "Order #" + id + " marked as paid"); }
        catch (IllegalArgumentException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/stock/orders";
    }
    @PostMapping("/{id}/cancel") public String cancel(@PathVariable Long id, Authentication a, RedirectAttributes ra) {
        try { service.cancel(id, a.getName(), true); ra.addFlashAttribute("msg", "Order #" + id + " cancelled, stock restored"); }
        catch (IllegalArgumentException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/stock/orders";
    }
}
