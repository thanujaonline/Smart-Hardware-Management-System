package lk.smarthardware.model;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
@Entity @Table(name = "supplier_invoices") @Getter @Setter @NoArgsConstructor
public class SupplierInvoice {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) private Supplier supplier;
    private String invoiceNo;
    @Column(precision = 12, scale = 2) private BigDecimal amount;
    @Column(precision = 12, scale = 2) private BigDecimal paidAmount = BigDecimal.ZERO;
    private LocalDate invoiceDate = LocalDate.now();
    private LocalDate dueDate;
    public BigDecimal getOutstanding() { return (amount == null ? BigDecimal.ZERO : amount).subtract(paidAmount == null ? BigDecimal.ZERO : paidAmount); }
    public boolean isOverdue() { return getOutstanding().signum() > 0 && dueDate != null && dueDate.isBefore(LocalDate.now()); }
}
