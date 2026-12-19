package lk.smarthardware.repository;
import lk.smarthardware.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
public interface CreditEntryRepository extends JpaRepository<CreditEntry, Long> {
    List<CreditEntry> findByContractorIdOrderByCreatedAtDesc(Long contractorId);
    List<CreditEntry> findByContractorIdAndTypeAndRemainingGreaterThanOrderByCreatedAtAsc(Long id, CreditType t, BigDecimal min);
    boolean existsByContractorIdAndTypeAndRemainingGreaterThanAndDueDateBefore(Long id, CreditType t, BigDecimal min, LocalDate d);
    Optional<CreditEntry> findFirstBySaleIdAndType(Long saleId, CreditType t);
}
