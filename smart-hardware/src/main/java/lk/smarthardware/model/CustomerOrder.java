package lk.smarthardware.model;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
@Entity @Table(name = "customer_orders") @Getter @Setter @NoArgsConstructor
public class CustomerOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String customerEmail;
    @Enumerated(EnumType.STRING) private OrderStatus status = OrderStatus.PLACED;
    @Enumerated(EnumType.STRING) private Fulfilment fulfilment = Fulfilment.PICKUP;
    private String address;
    private String note;
    private String phone;
    @Enumerated(EnumType.STRING) @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR) private OnlinePayment paymentMethod;
    @Enumerated(EnumType.STRING) @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR) private PaymentStatus paymentStatus;
    @Column(precision = 12, scale = 2) private java.math.BigDecimal transferAmount;   // amount the customer says they transferred
    private String transferBank;                                                        // the customer's bank
    private String slipUrl;                                                             // uploaded bank slip (image or PDF)
    @Column(length = 4) private String cardLast4;     // only the last 4 digits are ever stored
    private String bankReference;                     // customer's bank-transfer reference / slip number
    @Column(precision = 12, scale = 2) private BigDecimal total = BigDecimal.ZERO;
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime packedAt, readyAt, deliveredAt;
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    private List<OrderItem> items = new ArrayList<>();
}
