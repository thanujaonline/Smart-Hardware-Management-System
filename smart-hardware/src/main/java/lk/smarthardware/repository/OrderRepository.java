package lk.smarthardware.repository;
import lk.smarthardware.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {
    List<CustomerOrder> findByCustomerEmailOrderByCreatedAtDesc(String email);
    List<CustomerOrder> findByStatusInOrderByCreatedAtAsc(List<OrderStatus> statuses);
    List<CustomerOrder> findTop15ByStatusInOrderByCreatedAtDesc(List<OrderStatus> statuses);
}
