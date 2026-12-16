package erp.sales.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import erp.sales.model.OrderLine;
import erp.sales.model.Product;
import erp.sales.model.SalesOrder;
import erp.sales.repository.CustomerAccountRepository;
import erp.sales.repository.ProductRepository;
import erp.sales.repository.SalesOrderRepository;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderService {
    private final CustomerAccountRepository accounts;
    private final ProductRepository products;
    private final SalesOrderRepository orders;
    private final ShopSettingsService settings;

    private final InventoryService inventory;

    public OrderService(InventoryService inventory, CustomerAccountRepository accounts, ProductRepository products,
                        SalesOrderRepository orders, ShopSettingsService settings) {
        this.inventory = inventory;
        this.accounts = accounts;
        this.products = products;
        this.orders = orders;
        this.settings = settings;
    }

    public record Item(@Positive long productId, @Min(1) @Max(999) int quantity,
                       @NotNull @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal expectedUnitPrice,
                       @NotNull @Pattern(regexp = "CDF|EUR|USD") String expectedCurrency) {}

    public record OrderView(long id, String customerName, String customerEmail, Instant createdAt,
                            SalesOrder.Status status, String currency, BigDecimal total, List<OrderLine> lines) {
        OrderView(SalesOrder order) {
            this(order.getId(), order.getCustomerName(), order.getCustomerEmail(), order.getCreatedAt(),
                    order.getStatus(), order.getCurrency(), order.getTotal(), order.getLines());
        }
    }

    @Transactional
    public OrderView place(long accountId, UUID checkoutId, List<Item> items) {
        var account = accounts.findForUpdateById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        var existing = orders.findByAccount_IdAndCheckoutId(accountId, checkoutId);
        if (existing.isPresent()) {
            return new OrderView(existing.get());
        }
        var shop = settings.current();
        if (!shop.isOrderingEnabled() || shop.isQuoteRequired()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Les commandes directes sont indisponibles.");
        }

        var cart = validateCart(items);
        return new OrderView(create(new SalesOrder(account, checkoutId, cart.currency(), cart.lines())));
    }

    SalesOrder create(SalesOrder order) {
        var saved = orders.save(order);
        inventory.allocate(saved);
        return saved;
    }

    record Cart(String currency, List<OrderLine> lines) {}

    Cart validateCart(List<Item> items) {
        var ids = items.stream().map(Item::productId).toList();
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chaque article doit apparaître une seule fois.");
        }
        var catalog = products.findByIdInOrderByIdAsc(ids).stream().collect(
                Collectors.toMap(Product::getId, Function.identity()));
        if (catalog.size() != ids.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Un article du panier est introuvable.");
        }
        var currency = catalog.get(ids.getFirst()).getCurrency();
        if (catalog.values().stream().anyMatch(product -> !currency.equals(product.getCurrency()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Utilisez une seule devise par commande.");
        }
        for (var item : items) {
            var product = catalog.get(item.productId());
            if (product.getUnitPrice().compareTo(item.expectedUnitPrice()) != 0
                    || !product.getCurrency().equals(item.expectedCurrency())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Un prix a changé. Retirez l’article du panier puis ajoutez-le depuis le catalogue.");
            }
        }
        var lines = items.stream().map(item -> new OrderLine(catalog.get(item.productId()), item.quantity())).toList();
        return new Cart(currency, lines);
    }

    @Transactional(readOnly = true)
    public List<OrderView> forCustomer(long accountId) {
        return orders.findByAccount_IdOrderByIdDesc(accountId).stream().map(OrderView::new).toList();
    }

    @Transactional(readOnly = true)
    public List<OrderView> all() {
        return orders.findAllByOrderByIdDesc().stream().map(OrderView::new).toList();
    }

    @Transactional
    public OrderView confirm(long orderId) {
        var order = orders.findForUpdateById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Commande introuvable."));
        order.confirm();
        return new OrderView(order);
    }
}
