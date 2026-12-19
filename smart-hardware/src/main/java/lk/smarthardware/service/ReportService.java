package lk.smarthardware.service;
import lk.smarthardware.model.*;
import lk.smarthardware.repository.*;
import org.springframework.stereotype.Service;
import java.math.*;
import java.time.*;
import java.time.format.TextStyle;
import java.util.*;
@Service
public class ReportService {
    public static class Stat {
        private final String name; private BigDecimal qty = BigDecimal.ZERO, revenue = BigDecimal.ZERO, cost = BigDecimal.ZERO;
        Stat(String n) { name = n; }
        void add(BigDecimal q, BigDecimal r, BigDecimal c) { qty = qty.add(q); revenue = revenue.add(r); cost = cost.add(c); }
        public String getName() { return name; } public BigDecimal getQty() { return qty; }
        public BigDecimal getRevenue() { return revenue; } public BigDecimal getCost() { return cost; }
        public BigDecimal getProfit() { return revenue.subtract(cost); }
        public BigDecimal getMargin() { return revenue.signum() == 0 ? BigDecimal.ZERO : getProfit().multiply(BigDecimal.valueOf(100)).divide(revenue, 1, RoundingMode.HALF_UP); }
    }
    /** One sold line: when, what, net quantity (after returns), revenue actually received (after bill discount), cost. */
    private record Rec(LocalDateTime at, Product p, BigDecimal qty, BigDecimal revenue, BigDecimal cost) {}
    private final SaleRepository sales; private final OrderRepository orders; private final ContractorRepository contractors;
    private final SupplierInvoiceRepository invoices; private final CreditService credit;
    public ReportService(SaleRepository s, OrderRepository o, ContractorRepository c, SupplierInvoiceRepository i, CreditService cr) {
        sales = s; orders = o; contractors = c; invoices = i; credit = cr; }

    private List<Rec> records(LocalDateTime since) {
        List<Rec> out = new ArrayList<>();
        for (var s : sales.findByCreatedAtAfterOrderByCreatedAtDesc(since)) {
            var f = SalesService.netFactor(s);
            for (var i : s.getItems()) {
                var net = i.getQuantity().subtract(i.getReturnedQty() == null ? BigDecimal.ZERO : i.getReturnedQty());
                out.add(rec(s.getCreatedAt(), i.getProduct(), net, i.getUnitPrice().multiply(net).multiply(f)));
            }
        }
        for (var o : orders.findAll())
            if (o.getStatus() != OrderStatus.CANCELLED && o.getCreatedAt().isAfter(since))
                for (var i : o.getItems()) out.add(rec(o.getCreatedAt(), i.getProduct(), i.getQuantity(), i.getUnitPrice().multiply(i.getQuantity())));
        return out;
    }
    private Rec rec(LocalDateTime at, Product p, BigDecimal qty, BigDecimal revenue) {
        var cp = p.getCostPrice() == null ? BigDecimal.ZERO : p.getCostPrice();
        return new Rec(at, p, qty, revenue.setScale(2, RoundingMode.HALF_UP), cp.multiply(qty).setScale(2, RoundingMode.HALF_UP));
    }
    private static BigDecimal margin(BigDecimal rev, BigDecimal profit) {
        return rev.signum() == 0 ? BigDecimal.ZERO : profit.multiply(BigDecimal.valueOf(100)).divide(rev, 1, RoundingMode.HALF_UP); }

    /** US-07: profit = revenue received - cost price x net quantity (walk-in sales incl. discounts/returns + non-cancelled online orders). */
    public Map<String, Object> profit(int days) {
        LocalDateTime since = days <= 1 ? LocalDate.now().atStartOfDay() : LocalDateTime.now().minusDays(days);
        Map<Long, Stat> stats = new LinkedHashMap<>(); Map<String, BigDecimal> byCat = new TreeMap<>();
        BigDecimal rev = BigDecimal.ZERO, cost = BigDecimal.ZERO;
        for (var r : records(since)) {
            stats.computeIfAbsent(r.p().getId(), k -> new Stat(r.p().getName())).add(r.qty(), r.revenue(), r.cost());
            byCat.merge(r.p().getCategory() == null ? "Other" : r.p().getCategory(), r.revenue(), BigDecimal::add);
            rev = rev.add(r.revenue()); cost = cost.add(r.cost());
        }
        var profit = rev.subtract(cost);
        List<Stat> list = new ArrayList<>(stats.values()); list.sort(Comparator.comparing(Stat::getProfit));   // worst first
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("days", days); m.put("revenue", rev); m.put("cost", cost); m.put("profit", profit); m.put("margin", margin(rev, profit));
        m.put("stats", list);
        // revenue by category (highest first) for the bar chart
        List<Map<String, Object>> cats = new ArrayList<>();
        byCat.entrySet().stream().sorted((a, b) -> b.getValue().compareTo(a.getValue())).forEach(e -> cats.add(Map.of("name", e.getKey(), "revenue", e.getValue())));
        m.put("cats", cats);
        // 6-month revenue vs profit trend (always last 6 calendar months, independent of the Today/7/30 filter)
        var first = YearMonth.now().minusMonths(5);
        var recs = records(first.atDay(1).atStartOfDay());
        List<Map<String, Object>> trend = new ArrayList<>();
        for (int k = 0; k < 6; k++) {
            var ym = first.plusMonths(k); BigDecimal r = BigDecimal.ZERO, c = BigDecimal.ZERO;
            for (var x : recs) if (YearMonth.from(x.at()).equals(ym)) { r = r.add(x.revenue()); c = c.add(x.cost()); }
            trend.add(Map.of("label", ym.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH), "revenue", r, "profit", r.subtract(c)));
        }
        m.put("trend", trend);
        var all = contractors.findAll();
        m.put("receivable", all.stream().map(c -> c.getBalance() == null ? BigDecimal.ZERO : c.getBalance()).reduce(BigDecimal.ZERO, BigDecimal::add));
        m.put("overdueContractors", all.stream().filter(c -> credit.isOverdue(c.getId())).count());
        var inv = invoices.findAll();
        m.put("payable", inv.stream().map(SupplierInvoice::getOutstanding).reduce(BigDecimal.ZERO, BigDecimal::add));
        m.put("overdueInvoices", inv.stream().filter(SupplierInvoice::isOverdue).count());
        return m;
    }
}
