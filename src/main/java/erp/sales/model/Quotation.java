package erp.sales.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Entity
@Table(name = "quotations", uniqueConstraints = @UniqueConstraint(columnNames = {"account_id", "checkout_id"}))
public class Quotation {
    public enum Status { REQUESTED, SENT, ACCEPTED, REJECTED, EXPIRED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id")
    private CustomerAccount account;
    @Column(name = "checkout_id", nullable = false)
    private UUID checkoutId;
    private String customerName;
    private String customerEmail;
    private String currency;
    private Instant createdAt;
    private Instant sentAt;
    private Instant decidedAt;
    private LocalDate validUntil;
    @Column(precision = 5, scale = 2)
    private BigDecimal discount = BigDecimal.ZERO;
    @OneToOne(fetch = FetchType.LAZY)
    private SalesOrder salesOrder;

    @ElementCollection
    @CollectionTable(name = "quotation_requests", joinColumns = @JoinColumn(name = "quotation_id"))
    @OrderColumn(name = "line_number")
    private List<OrderLine> requested = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "quotation_offers", joinColumns = @JoinColumn(name = "quotation_id"))
    @OrderColumn(name = "line_number")
    private List<OrderLine> offered = new ArrayList<>();

    protected Quotation() {}

    public Quotation(CustomerAccount account, UUID checkoutId, String currency, List<OrderLine> lines) {
        this.account = account;
        this.checkoutId = checkoutId;
        this.customerName = account.getCustomer().getName();
        this.customerEmail = account.getCustomer().getEmail();
        this.currency = currency;
        this.createdAt = Instant.now();
        this.requested.addAll(lines);
    }

    public Status status() {
        if (sentAt == null) return Status.REQUESTED;
        if (salesOrder != null) return Status.ACCEPTED;
        if (decidedAt != null) return Status.REJECTED;
        return validUntil.isBefore(LocalDate.now()) ? Status.EXPIRED : Status.SENT;
    }

    public void send(List<OrderLine> lines, BigDecimal discount, LocalDate validUntil) {
        this.offered.addAll(lines);
        this.discount = discount;
        this.validUntil = validUntil;
        this.sentAt = Instant.now();
    }

    public List<OrderLine> netLines() {
        if (sentAt == null) return getRequested();
        var factor = BigDecimal.ONE.subtract(discount.movePointLeft(2));
        return offered.stream().map(line -> new OrderLine(line,
                line.getUnitPrice().multiply(factor).setScale(2, RoundingMode.HALF_UP), line.getQuantity())).toList();
    }

    public void decide(SalesOrder order) {
        this.salesOrder = order;
        this.decidedAt = Instant.now();
    }

    public Long getId() { return id; }
    public CustomerAccount getAccount() { return account; }
    public String getCustomerName() { return customerName; }
    public String getCustomerEmail() { return customerEmail; }
    public String getCurrency() { return currency; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getSentAt() { return sentAt; }
    public Instant getDecidedAt() { return decidedAt; }
    public LocalDate getValidUntil() { return validUntil; }
    public BigDecimal getDiscount() { return discount; }
    public Long getOrderId() { return salesOrder == null ? null : salesOrder.getId(); }
    public List<OrderLine> getRequested() { return List.copyOf(requested); }
    public List<OrderLine> getOffered() { return List.copyOf(offered); }
}
