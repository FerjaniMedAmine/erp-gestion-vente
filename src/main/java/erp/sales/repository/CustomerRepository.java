package erp.sales.repository;

import java.util.List;
import erp.sales.model.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    List<Customer> findAllByOrderByNameAscIdAsc();
}
