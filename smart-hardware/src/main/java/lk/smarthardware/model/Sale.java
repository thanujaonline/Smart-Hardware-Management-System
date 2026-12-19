package lk.smarthardware.model;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
@Entity @Table(name = "sales") @Getter @Setter @NoArgsConstructor
public class Sale {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String cashierEmail;
    private String customerName;
    @ManyToOne private Contractor contractor;      // set for CREDIT sales
    @Enumerated(EnumType.STRING) private PaymentMethod paymentMethod;
    @Column(precision = 12, scale = 2) private BigDecimal total = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal amountPaid = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal changeGiven = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal refundedTotal = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal discountAmount = BigDecimal.ZERO;
    @Column(length = 4) private String cardLast4;      // only the last 4 digits are ever stored   // bill discount in Rs. (total is already net of it)
    private LocalDateTime createdAt = LocalDateTime.now();
    @OneToMany(mappedBy = "sale", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    private List<SaleItem> items = new ArrayList<>();
}
