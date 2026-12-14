package erp.sales.repository;

import java.util.List;
import erp.sales.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findAllByOrderByNameAscIdAsc();
}
