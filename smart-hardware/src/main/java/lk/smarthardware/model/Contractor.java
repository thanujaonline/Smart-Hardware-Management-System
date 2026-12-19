package lk.smarthardware.model;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;
@Entity @Table(name = "contractors") @Getter @Setter @NoArgsConstructor
public class Contractor {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @NotBlank private String name;
    private String phone;
    @NotNull @PositiveOrZero @Column(precision = 12, scale = 2) private BigDecimal creditLimit = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal balance = BigDecimal.ZERO;   // outstanding debt
    @NotNull @Min(1) private Integer paymentTermDays = 30;
    private boolean active = true;
}
