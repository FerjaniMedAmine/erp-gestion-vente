package erp.sales.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "shop_settings")
public class ShopSettings {
    @Id
    private Integer id = 1;

    @Version
    private Long version;

    @Column(nullable = false, length = 80)
    private String shopName = "Gestion de vente";

    @Column(nullable = false)
    private boolean orderingEnabled = true;

    @Column(nullable = false)
    private boolean quoteRequired;

    public Integer getId() { return id; }
    public String getShopName() { return shopName; }
    public boolean isOrderingEnabled() { return orderingEnabled; }
    public boolean isQuoteRequired() { return quoteRequired; }

    public void update(String shopName, boolean orderingEnabled, boolean quoteRequired) {
        this.shopName = shopName.strip();
        this.orderingEnabled = orderingEnabled;
        this.quoteRequired = quoteRequired;
    }
}
