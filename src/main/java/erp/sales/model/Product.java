package erp.sales.model;

import java.math.BigDecimal;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.Check;

@Entity
@Table(name = "products", uniqueConstraints = @UniqueConstraint(name = "products_sku_key", columnNames = "sku"))
@Check(constraints = """
        sku = upper(btrim(sku)) AND sku <> '' AND btrim(name) <> ''
        AND kind IN ('BIEN', 'SERVICE') AND unit_price >= 0
        AND currency IN ('CDF', 'EUR', 'USD')
        """)
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String sku;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 10)
    private String kind;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, columnDefinition = "integer default 0 check (stock >= 0)")
    private int stock;

    public Integer getStock() { return "BIEN".equals(kind) ? stock : null; }

    public void setStock(int quantity) {
        if (quantity < 0 || !"BIEN".equals(kind)) throw new IllegalArgumentException();
        stock = quantity;
    }

    protected Product() {}

    public Product(String sku, String name, String kind, BigDecimal unitPrice, String currency) {
        this.sku = sku;
        this.name = name;
        this.kind = kind;
        this.unitPrice = unitPrice;
        this.currency = currency;
    }

    public Long getId() { return id; }
    public String getSku() { return sku; }
    public String getName() { return name; }
    public String getKind() { return kind; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public String getCurrency() { return currency; }

    public void changePrice(BigDecimal unitPrice, String currency) {
        this.unitPrice = unitPrice;
        this.currency = currency;
    }
}
