package erp.sales.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "stock_movements", indexes = @Index(columnList = "product_id,id"))
public class StockMovement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;
    private Instant createdAt;
    private int delta;
    private int balance;
    private String reason;
    private Long orderId;

    protected StockMovement() {}

    public StockMovement(Product product, int balance, String reason, Long orderId) {
        this.product = product;
        this.createdAt = Instant.now();
        this.delta = balance - product.getStock();
        this.balance = balance;
        this.reason = reason;
        this.orderId = orderId;
        product.setStock(balance);
    }

    public Long getId() { return id; }
    public Instant getCreatedAt() { return createdAt; }
    public int getDelta() { return delta; }
    public int getBalance() { return balance; }
    public String getReason() { return reason; }
    public Long getOrderId() { return orderId; }
}
