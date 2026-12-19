package lk.smarthardware.repository;
import lk.smarthardware.model.StockMovement;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {
    List<StockMovement> findTop10ByProductIdOrderByCreatedAtDesc(Long productId);
    boolean existsByProductId(Long productId);
    @Query("select sum(m.quantity) from StockMovement m where m.product.id = :pid "
         + "and m.type = lk.smarthardware.model.MovementType.ISSUE and m.createdAt >= :since")
    BigDecimal issuedSince(@Param("pid") Long pid, @Param("since") LocalDateTime since);
}
