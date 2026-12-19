package lk.smarthardware.service;
import lk.smarthardware.model.*;
import lk.smarthardware.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
@Service
public class CreditService {
    private final ContractorRepository contractors; private final CreditEntryRepository entries;
    public CreditService(ContractorRepository c, CreditEntryRepository e) { contractors = c; entries = e; }

    /** US-05: overdue = any unpaid charge whose due date has passed. */
    public boolean isOverdue(Long contractorId) {
        return entries.existsByContractorIdAndTypeAndRemainingGreaterThanAndDueDateBefore(contractorId, CreditType.CHARGE, BigDecimal.ZERO, LocalDate.now());
    }
    /** US-04: credit purchase. Blocked when overdue (US-05) or when it would pass the credit limit. Exactly at the limit is allowed. */
    @Transactional
    public Contractor charge(Long contractorId, BigDecimal amount, Long saleId, String user) {
        if (contractorId == null) throw new IllegalArgumentException("Select a contractor for credit sales");
        var c = contractors.findById(contractorId).orElseThrow(() -> new IllegalArgumentException("Contractor not found"));
        if (!c.isActive()) throw new IllegalArgumentException("This contractor account is disabled");
        if (isOverdue(contractorId)) throw new IllegalArgumentException("Contractor has an overdue balance. Credit sales are blocked until it is paid");
        if (c.getBalance().add(amount).compareTo(c.getCreditLimit()) > 0)
            throw new IllegalArgumentException("Credit limit exceeded. Limit Rs. " + c.getCreditLimit() + ", current balance Rs. " + c.getBalance());
        var e = new CreditEntry(); e.setContractor(c); e.setType(CreditType.CHARGE); e.setAmount(amount); e.setRemaining(amount);
        e.setSaleId(saleId); e.setDueDate(LocalDate.now().plusDays(c.getPaymentTermDays())); e.setRecordedBy(user); e.setNote("Credit sale #" + saleId);
        entries.save(e); c.setBalance(c.getBalance().add(amount)); return contractors.save(c);
    }
    /** US-06: partial or full payment; applied to the oldest unpaid charges first. */
    @Transactional
    public void pay(Long contractorId, BigDecimal amount, String note, String user) {
        var c = contractors.findById(contractorId).orElseThrow(() -> new IllegalArgumentException("Contractor not found"));
        if (amount == null || amount.signum() <= 0) throw new IllegalArgumentException("Payment must be greater than 0");
        if (amount.compareTo(c.getBalance()) > 0) throw new IllegalArgumentException("Payment is more than the outstanding balance (Rs. " + c.getBalance() + ")");
        BigDecimal left = amount;
        for (var ch : entries.findByContractorIdAndTypeAndRemainingGreaterThanOrderByCreatedAtAsc(contractorId, CreditType.CHARGE, BigDecimal.ZERO)) {
            if (left.signum() == 0) break;
            var take = ch.getRemaining().min(left); ch.setRemaining(ch.getRemaining().subtract(take)); entries.save(ch); left = left.subtract(take);
        }
        var p = new CreditEntry(); p.setContractor(c); p.setType(CreditType.PAYMENT); p.setAmount(amount); p.setNote(note); p.setRecordedBy(user);
        entries.save(p); c.setBalance(c.getBalance().subtract(amount)); contractors.save(c);
    }
    /** Returned goods on a credit sale reduce the debt. */
    @Transactional
    public void reduceCharge(Long saleId, BigDecimal refund) {
        entries.findFirstBySaleIdAndType(saleId, CreditType.CHARGE).ifPresent(ch -> {
            var cut = ch.getRemaining().min(refund); ch.setRemaining(ch.getRemaining().subtract(cut)); entries.save(ch);
            var c = ch.getContractor(); c.setBalance(c.getBalance().subtract(cut)); contractors.save(c);
        });
    }
}
