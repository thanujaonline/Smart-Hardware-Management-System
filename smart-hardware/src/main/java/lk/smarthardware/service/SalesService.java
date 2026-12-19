package lk.smarthardware.service;
import lk.smarthardware.model.*;
import lk.smarthardware.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.util.Map;
@Service
public class SalesService {
    private final SaleRepository sales; private final ProductRepository products; private final StockService stock; private final CreditService credit;
    public SalesService(SaleRepository s, ProductRepository p, StockService st, CreditService c) { sales = s; products = p; stock = st; credit = c; }

    @Transactional
    public Sale checkout(String cashier, Map<Long, BigDecimal> cart, PaymentMethod method, BigDecimal paid, String customer) {
        return checkout(cashier, cart, method, paid, customer, null);
    }
    /** US-18 + US-04: fractional pricing; CASH / CARD / CREDIT (needs a contractor). Everything is one transaction. */
    @Transactional
    public Sale checkout(String cashier, Map<Long, BigDecimal> cart, PaymentMethod method, BigDecimal paid, String customer, Long contractorId) {
        return checkout(cashier, cart, method, paid, customer, contractorId, null);
    }
    /** Same as above with an optional bill discount in percent (0-100). Sale.total stores the NET amount. */
    @Transactional
    public Sale checkout(String cashier, Map<Long, BigDecimal> cart, PaymentMethod method, BigDecimal paid, String customer, Long contractorId, BigDecimal discountPercent) {
        if (cart.isEmpty()) throw new IllegalArgumentException("The sale is empty");
        var s = new Sale(); s.setCashierEmail(cashier); s.setPaymentMethod(method); s.setCustomerName(customer);
        BigDecimal total = BigDecimal.ZERO;
        for (var e : cart.entrySet()) {
            var p = products.findById(e.getKey()).orElseThrow(() -> new IllegalArgumentException("Product no longer exists"));
            if (p.getSellingPrice() == null || p.getSellingPrice().signum() <= 0) throw new IllegalArgumentException(p.getName() + " has no price set");
            stock.issue(p.getId(), e.getValue(), "POS sale", cashier);
            var it = new SaleItem(); it.setSale(s); it.setProduct(p); it.setQuantity(e.getValue()); it.setUnitPrice(p.getSellingPrice());
            it.setLineTotal(p.getSellingPrice().multiply(e.getValue()).setScale(2, RoundingMode.HALF_UP));
            s.getItems().add(it); total = total.add(it.getLineTotal());
        }
        BigDecimal pct = discountPercent == null ? BigDecimal.ZERO : discountPercent;
        if (pct.signum() < 0 || pct.compareTo(BigDecimal.valueOf(100)) > 0) throw new IllegalArgumentException("Discount must be between 0 and 100%");
        BigDecimal discount = total.multiply(pct).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        total = total.subtract(discount); s.setDiscountAmount(discount);
        s.setTotal(total);
        if (method == PaymentMethod.CASH) {
            if (paid == null || paid.compareTo(total) < 0) throw new IllegalArgumentException("Cash received is less than the total");
            s.setAmountPaid(paid); s.setChangeGiven(paid.subtract(total));
        } else if (method == PaymentMethod.CARD) s.setAmountPaid(total);
        var saved = sales.save(s);
        if (method == PaymentMethod.CREDIT) saved.setContractor(credit.charge(contractorId, total, saved.getId(), cashier));   // may reject -> whole sale rolls back
        return saved;
    }
    /** Share of the list price the customer really paid (1 = no discount). Used for refunds and profit. */
    public static BigDecimal netFactor(Sale s) {
        BigDecimal gross = s.getItems().stream().map(SaleItem::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal d = s.getDiscountAmount() == null ? BigDecimal.ZERO : s.getDiscountAmount();
        if (d.signum() <= 0 || gross.signum() <= 0) return BigDecimal.ONE;
        return gross.subtract(d).divide(gross, 10, RoundingMode.HALF_UP);
    }
    @Transactional
    public BigDecimal returnItems(Long saleId, Map<Long, BigDecimal> qtyByItem, String user) { return returnItems(saleId, qtyByItem, user, null); }
    @Transactional
    public BigDecimal returnItems(Long saleId, Map<Long, BigDecimal> qtyByItem, String user, String reason) {
        var s = sales.findById(saleId).orElseThrow(() -> new IllegalArgumentException("Sale not found"));
        BigDecimal refund = BigDecimal.ZERO; BigDecimal factor = netFactor(s);
        for (var it : s.getItems()) {
            var q = qtyByItem.get(it.getId());
            if (q == null || q.signum() == 0) continue;
            if (q.signum() < 0) throw new IllegalArgumentException("Return quantity cannot be negative");
            if (q.compareTo(it.getQuantity().subtract(it.getReturnedQty())) > 0)
                throw new IllegalArgumentException("Cannot return more than was sold: " + it.getProduct().getName());
            stock.receive(it.getProduct().getId(), q, false, "Return of sale #" + saleId + (reason == null || reason.isBlank() ? "" : " - " + reason), user);
            it.setReturnedQty(it.getReturnedQty().add(q));
            refund = refund.add(it.getUnitPrice().multiply(q).multiply(factor).setScale(2, RoundingMode.HALF_UP));
        }
        if (refund.signum() == 0) throw new IllegalArgumentException("Enter a quantity to return");
        s.setRefundedTotal(s.getRefundedTotal().add(refund)); sales.save(s);
        if (s.getPaymentMethod() == PaymentMethod.CREDIT) credit.reduceCharge(saleId, refund);
        return refund;
    }
}
