package erp.sales.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import erp.sales.model.SalesOrder;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface SalesOrderRepository extends JpaRepository<SalesOrder, Long> {
    @EntityGraph(attributePaths = "lines")
    List<SalesOrder> findByAccount_IdOrderByIdDesc(Long accountId);

    @EntityGraph(attributePaths = "lines")
    List<SalesOrder> findAllByOrderByIdDesc();

    Optional<SalesOrder> findByAccount_IdAndCheckoutId(Long accountId, UUID checkoutId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<SalesOrder> findForUpdateById(Long id);
}
