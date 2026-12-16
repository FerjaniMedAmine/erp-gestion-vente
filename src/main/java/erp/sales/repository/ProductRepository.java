package erp.sales.repository;

import java.util.List;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import java.util.Optional;
import erp.sales.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Product> findForUpdateById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Product> findByIdInOrderByIdAsc(List<Long> ids);

    List<Product> findAllByOrderByNameAscIdAsc();
}
