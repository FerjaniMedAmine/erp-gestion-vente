package erp.sales.repository;

import java.util.Optional;
import erp.sales.model.CustomerAccount;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface CustomerAccountRepository extends JpaRepository<CustomerAccount, Long> {
    Optional<CustomerAccount> findByCustomer_Email(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CustomerAccount> findForUpdateById(Long id);
}
