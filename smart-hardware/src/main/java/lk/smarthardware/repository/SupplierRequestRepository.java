package lk.smarthardware.repository;
import lk.smarthardware.model.SupplierRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface SupplierRequestRepository extends JpaRepository<SupplierRequest, Long> {
    List<SupplierRequest> findBySupplierIdOrderByCreatedAtDesc(Long supplierId);
}
