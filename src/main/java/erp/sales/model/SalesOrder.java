package erp.sales.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "sales_orders", uniqueConstraints = @UniqueConstraint(
        name = "sales_orders_account_checkout_key", columnNames = {"account_id", "checkout_id"}))
public class SalesOrder {
    public enum Status { PENDING, CONFIRMED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private CustomerAccount account;

    @Column(name = "checkout_id", nullable = false)
    private UUID checkoutId;

    @Column(nullable = false, length = 150)
    private String customerName;

    @Column(nullable = false, length = 254)
    private String customerEmail;

    @Column(nullable = false)
    private Instant createdAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal total;

    @ElementCollection
    @CollectionTable(name = "sales_order_lines", joinColumns = @JoinColumn(name = "order_id"))
    @OrderColumn(name = "line_number", nullable = false)
    private List<OrderLine> lines = new ArrayList<>();

    protected SalesOrder() {}

    public SalesOrder(CustomerAccount account, UUID checkoutId, String currency, List<OrderLine> lines) {
        this.account = account;
        this.checkoutId = checkoutId;
        this.customerName = account.getCustomer().getName();
        this.customerEmail = account.getCustomer().getEmail();
        this.createdAt = Instant.now();
        this.status = Status.PENDING;
        this.currency = currency;
        this.lines.addAll(lines);
        this.total = lines.stream().map(OrderLine::getSubtotal).reduce(BigDecimal::add).orElseThrow();
    }

    public Long getId() { return id; }
    public String getCustomerName() { return customerName; }
    public String getCustomerEmail() { return customerEmail; }
    public Instant getCreatedAt() { return createdAt; }
    public Status getStatus() { return status; }
    public String getCurrency() { return currency; }
    public BigDecimal getTotal() { return total; }
    public List<OrderLine> getLines() { return List.copyOf(lines); }

    public void confirm() {
        status = Status.CONFIRMED;
    }
}
