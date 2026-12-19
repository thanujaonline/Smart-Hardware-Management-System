package lk.smarthardware.model;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
@Entity @Table(name = "products") @Getter @Setter @NoArgsConstructor
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @NotBlank private String name;
    private String category;                                  // Cement, Steel, Pipes ...
    @Column(length = 600) private String imageUrl;            // optional product photo link
    @Column(unique = true) private String barcode;            // "Item No." - number used for stock lookup (auto-generated when left blank)
    @NotNull @Enumerated(EnumType.STRING) private Unit baseUnit;
    @Column(precision = 12, scale = 3) private BigDecimal quantity = BigDecimal.ZERO;
    @NotNull @PositiveOrZero @Column(precision = 12, scale = 3) private BigDecimal reorderLevel = BigDecimal.ZERO;
    private String packName;                                   // e.g. "Roll", "Pallet"
    @Column(precision = 12, scale = 3) private BigDecimal packSize;   // base units per pack
    @Column(precision = 12, scale = 2) private BigDecimal costPrice = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal sellingPrice = BigDecimal.ZERO;
    private LocalDate expiryDate;
    /** Photo shown in the shop: the uploaded/linked photo, otherwise a picture for the category. */
    public String getImage() {
        if (imageUrl != null && !imageUrl.isBlank()) return imageUrl;
        return imageForCategory(category);
    }
    public static String imageForCategory(String category) {
        String c = category == null ? "" : category.trim().toLowerCase();
        return switch (c) {
            case "cement", "steel", "sand", "pipes", "paint", "timber", "tools", "roofing" -> "/img/cat/" + c + ".svg";
            default -> "/img/cat/default.svg";
        };
    }
}
