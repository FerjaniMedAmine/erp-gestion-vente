package erp.sales.repository;

import erp.sales.model.Quotation;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface QuotationRepository extends JpaRepository<Quotation, Long> {
    List<Quotation> findByAccount_IdOrderByIdDesc(Long accountId);
    List<Quotation> findAllByOrderByIdDesc();
    Optional<Quotation> findByAccount_IdAndCheckoutId(Long accountId, UUID checkoutId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Quotation> findForUpdateById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Quotation> findForUpdateByIdAndAccount_Id(Long id, Long accountId);
}
