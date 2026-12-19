package lk.smarthardware.model;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
@Entity @Table(name = "stock_movements") @Getter @Setter @NoArgsConstructor
public class StockMovement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) private Product product;
    @Enumerated(EnumType.STRING) private MovementType type;
    @Column(precision = 12, scale = 3) private BigDecimal quantity;      // signed change in base units
    @Column(precision = 12, scale = 3) private BigDecimal balanceAfter;
    private String note;
    private String performedBy;
    private LocalDateTime createdAt = LocalDateTime.now();
}
