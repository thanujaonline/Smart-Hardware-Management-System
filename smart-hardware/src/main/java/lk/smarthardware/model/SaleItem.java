package lk.smarthardware.model;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
@Entity @Table(name = "sale_items") @Getter @Setter @NoArgsConstructor
public class SaleItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) private Sale sale;
    @ManyToOne(optional = false) private Product product;
    @Column(precision = 12, scale = 3) private BigDecimal quantity;
    @Column(precision = 12, scale = 2) private BigDecimal unitPrice;
    @Column(precision = 12, scale = 2) private BigDecimal lineTotal;
    @Column(precision = 12, scale = 3) private BigDecimal returnedQty = BigDecimal.ZERO;
}
