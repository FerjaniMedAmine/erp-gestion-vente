package erp.sales.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "customer_accounts")
public class CustomerAccount {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false, unique = true)
    private Customer customer;

    @Column(name = "password_hash", nullable = false, length = 60)
    private String passwordHash;

    protected CustomerAccount() {}

    public CustomerAccount(Customer customer, String passwordHash) {
        this.customer = customer;
        this.passwordHash = passwordHash;
    }

    public Long getId() { return id; }
    public Customer getCustomer() { return customer; }
    public String getPasswordHash() { return passwordHash; }
}
