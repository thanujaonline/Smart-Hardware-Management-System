package lk.smarthardware.repository;
import lk.smarthardware.model.SupplierInvoice;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface SupplierInvoiceRepository extends JpaRepository<SupplierInvoice, Long> {
    List<SupplierInvoice> findBySupplierIdOrderByInvoiceDateDesc(Long supplierId);
}
