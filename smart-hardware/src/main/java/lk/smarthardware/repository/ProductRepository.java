package lk.smarthardware.repository;
import lk.smarthardware.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.*;
public interface ProductRepository extends JpaRepository<Product, Long> {
    Optional<Product> findByBarcode(String barcode);
    List<Product> findByNameContainingIgnoreCaseOrBarcodeContaining(String name, String barcode);
    List<Product> findByExpiryDateBefore(LocalDate d);
    List<Product> findByExpiryDateBetween(LocalDate from, LocalDate to);
}
