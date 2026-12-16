package erp.sales.repository;

import erp.sales.model.StockMovement;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {
    List<StockMovement> findTop100ByProduct_IdOrderByIdDesc(long productId);
}
