package lk.smarthardware.model;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.*;
@Entity @Table(name = "credit_entries") @Getter @Setter @NoArgsConstructor
public class CreditEntry {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) private Contractor contractor;
    @Enumerated(EnumType.STRING) private CreditType type;
    @Column(precision = 12, scale = 2) private BigDecimal amount;
    @Column(precision = 12, scale = 2) private BigDecimal remaining = BigDecimal.ZERO;   // unpaid part of a CHARGE
    private Long saleId;
    private LocalDate dueDate;
    private LocalDateTime createdAt = LocalDateTime.now();
    private String note;
    private String recordedBy;
}
