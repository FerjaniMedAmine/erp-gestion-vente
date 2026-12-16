package erp.sales.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import erp.sales.model.Customer;
import erp.sales.model.Product;
import erp.sales.repository.CustomerRepository;
import erp.sales.repository.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CatalogService {
    private final CustomerRepository customers;
    private final ProductRepository products;

    private final InventoryService inventory;

    public CatalogService(CustomerRepository customers, ProductRepository products, InventoryService inventory) {
        this.inventory = inventory;
        this.customers = customers;
        this.products = products;
    }

    public List<Customer> customers() {
        return customers.findAllByOrderByNameAscIdAsc();
    }

    public Customer createCustomer(String name, String email, String phone, String billingAddress) {
        return customers.save(new Customer(name.strip(), email.strip().toLowerCase(Locale.ROOT),
                Objects.toString(phone, "").strip(), Objects.toString(billingAddress, "").strip()));
    }

    public List<Product> products() {
        return products.findAllByOrderByNameAscIdAsc();
    }

    @Transactional
    public Product createProduct(String sku, String name, String kind, BigDecimal unitPrice, String currency, int stock) {
        var product = products.save(new Product(sku.toUpperCase(Locale.ROOT), name.strip(), kind, unitPrice.setScale(2), currency));
        return stock == 0 ? product : inventory.adjust(product.getId(), 0, stock, "Stock initial");
    }

    @Transactional
    public Product changePrice(long productId, BigDecimal unitPrice, String currency) {
        var product = products.findForUpdateById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produit introuvable."));
        product.changePrice(unitPrice.setScale(2), currency);
        return product;
    }
}
