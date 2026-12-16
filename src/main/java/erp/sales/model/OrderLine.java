package erp.sales.model;

import java.math.BigDecimal;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class OrderLine {
    @Column(nullable = false)
    private Long productId;

    @Column(nullable = false, length = 50)
    private String sku;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private int quantity;

    protected OrderLine() {}

    public OrderLine(Product product, int quantity) {
        this.productId = product.getId();
        this.sku = product.getSku();
        this.name = product.getName();
        this.unitPrice = product.getUnitPrice();
        this.quantity = quantity;
    }

    public OrderLine(OrderLine source, BigDecimal price, int quantity) {
        this.productId = source.productId;
        this.sku = source.sku;
        this.name = source.name;
        this.unitPrice = price;
        this.quantity = quantity;
    }

    public Long getProductId() { return productId; }
    public String getSku() { return sku; }
    public String getName() { return name; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public int getQuantity() { return quantity; }
    public BigDecimal getSubtotal() { return unitPrice.multiply(BigDecimal.valueOf(quantity)); }
}
