package lk.smarthardware.service;
import lk.smarthardware.model.*;
import lk.smarthardware.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.time.LocalDateTime;
import java.util.Map;
@Service
public class OrderService {
    private final OrderRepository orders; private final ProductRepository products; private final StockService stock;
    public OrderService(OrderRepository o, ProductRepository p, StockService s) { orders = o; products = p; stock = s; }

    /** US-15: checkout. Stock is deducted immediately; any failure rolls the whole order back. */
    public CustomerOrder place(String email, Map<Long, BigDecimal> cart, Fulfilment f, String address, String note) {
        return place(email, cart, f, address, note, null, null, null, null);
    }
    /** Checkout with payment details: CARD = paid now (last 4 digits kept), BANK_TRANSFER = waits for staff to confirm, CASH_ON_DELIVERY = pay when received. */
    public CustomerOrder place(String email, Map<Long, BigDecimal> cart, Fulfilment f, String address, String note,
                               OnlinePayment pay, String cardLast4, String bankRef, String phone) {
        return place(email, cart, f, address, note, pay, cardLast4, bankRef, phone, null, null, null);
    }
    /** Full checkout: for BANK_TRANSFER the amount, the customer's bank and the uploaded slip are kept for the shop to verify. */
    @Transactional
    public CustomerOrder place(String email, Map<Long, BigDecimal> cart, Fulfilment f, String address, String note,
                               OnlinePayment pay, String cardLast4, String bankRef, String phone,
                               BigDecimal transferAmount, String transferBank, String slipUrl) {
        if (cart.isEmpty()) throw new IllegalArgumentException("Your cart is empty");
        if (f == Fulfilment.DELIVERY && (address == null || address.isBlank()))
            throw new IllegalArgumentException("Delivery address is required");
        var o = new CustomerOrder(); o.setCustomerEmail(email); o.setFulfilment(f); o.setAddress(address); o.setNote(note);
        BigDecimal total = BigDecimal.ZERO;
        for (var e : cart.entrySet()) {
            var p = products.findById(e.getKey()).orElseThrow(() -> new IllegalArgumentException("A product no longer exists"));
            if (p.getSellingPrice() == null || p.getSellingPrice().signum() <= 0)
                throw new IllegalArgumentException(p.getName() + " has no price set");
            stock.issue(p.getId(), e.getValue(), "Online order by " + email, email);   // throws if not enough stock
            var it = new OrderItem(); it.setOrder(o); it.setProduct(p); it.setQuantity(e.getValue());
            it.setUnitPrice(p.getSellingPrice());
            it.setLineTotal(p.getSellingPrice().multiply(e.getValue()).setScale(2, RoundingMode.HALF_UP));
            o.getItems().add(it); total = total.add(it.getLineTotal());
        }
        o.setTotal(total);
        OnlinePayment pm = pay == null ? OnlinePayment.CASH_ON_DELIVERY : pay;
        o.setPaymentMethod(pm); o.setCardLast4(cardLast4); o.setBankReference(bankRef); o.setPhone(phone);
        o.setTransferAmount(transferAmount); o.setTransferBank(transferBank); o.setSlipUrl(slipUrl);
        o.setPaymentStatus(pm == OnlinePayment.CARD ? PaymentStatus.PAID
                : pm == OnlinePayment.BANK_TRANSFER ? PaymentStatus.PENDING_VERIFICATION : PaymentStatus.PAY_ON_DELIVERY);
        return orders.save(o);
    }
    /** Staff confirms that a bank transfer arrived or that the cash was collected. */
    @Transactional
    public void markPaid(Long id) {
        var o = orders.findById(id).orElseThrow(() -> new IllegalArgumentException("Order not found"));
        if (o.getStatus() == OrderStatus.CANCELLED) throw new IllegalArgumentException("A cancelled order cannot be marked paid");
        o.setPaymentStatus(PaymentStatus.PAID); orders.save(o);
    }
    /** US-17: Placed -> Packed -> Ready -> Delivered, one step at a time. */
    @Transactional
    public void advance(Long id) {
        var o = orders.findById(id).orElseThrow(() -> new IllegalArgumentException("Order not found"));
        var next = o.getStatus().next();
        if (next == null) throw new IllegalArgumentException("This order cannot move further");
        var now = LocalDateTime.now();
        o.setStatus(next);
        if (next == OrderStatus.PACKED) o.setPackedAt(now);
        else if (next == OrderStatus.READY) o.setReadyAt(now);
        else if (next == OrderStatus.DELIVERED) o.setDeliveredAt(now);
        orders.save(o);
    }
    /** Customer: only while PLACED. Staff: until READY. Stock is restored. */
    @Transactional
    public void cancel(Long id, String requester, boolean staff) {
        var o = orders.findById(id).orElseThrow(() -> new IllegalArgumentException("Order not found"));
        if (!staff && !o.getCustomerEmail().equals(requester)) throw new IllegalArgumentException("Not your order");
        boolean ok = o.getStatus() == OrderStatus.PLACED || (staff && o.getStatus() == OrderStatus.PACKED);
        if (!ok) throw new IllegalArgumentException("This order can no longer be cancelled");
        for (var it : o.getItems())
            stock.receive(it.getProduct().getId(), it.getQuantity(), false, "Order #" + id + " cancelled", requester);
        o.setStatus(OrderStatus.CANCELLED); orders.save(o);
    }
}
