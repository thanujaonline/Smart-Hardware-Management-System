package lk.smarthardware.model;
import jakarta.persistence.*;
import lombok.*;
import java.time.*;
@Entity @Table(name = "supplier_requests") @Getter @Setter @NoArgsConstructor
public class SupplierRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) private Supplier supplier;
    private String productName;
    private String quantityText;
    @Enumerated(EnumType.STRING) private RequestStatus status = RequestStatus.REQUESTED;
    @Column(precision = 12, scale = 3) private java.math.BigDecimal quantity;
    @Column(precision = 12, scale = 2) private java.math.BigDecimal unitPrice;    // price per unit the shop agreed to pay
    @Enumerated(EnumType.STRING) @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR) private RequestChannel channel = RequestChannel.SYSTEM;
    private String requestedBy;
    private String note;                                   // shop's note, e.g. "agreed on phone with Mr. Perera"
    private String supplierNote;
    private LocalDate expectedDate;
    private LocalDateTime createdAt = LocalDateTime.now();
    public java.math.BigDecimal getTotal() {
        return (quantity == null || unitPrice == null) ? null : quantity.multiply(unitPrice).setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
