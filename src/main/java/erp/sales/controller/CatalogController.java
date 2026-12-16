package erp.sales.controller;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import erp.sales.model.Customer;
import erp.sales.model.StockMovement;
import erp.sales.service.InventoryService;
import erp.sales.model.Product;
import erp.sales.service.CatalogService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class CatalogController {
    private final CatalogService catalog;

    private final InventoryService inventory;

    CatalogController(CatalogService catalog, InventoryService inventory) {
        this.inventory = inventory;
        this.catalog = catalog;
    }

    record CustomerInput(@NotBlank @Size(max=150) String name, @NotBlank @Email @Size(max=254) String email,
                         @Size(max=40) String phone, @Size(max=300) String billingAddress) {}
    record ProductInput(@NotBlank @Pattern(regexp="[a-zA-Z0-9][a-zA-Z0-9._-]{0,49}") String sku,
                        @NotBlank @Size(max=150) String name, @NotNull @Pattern(regexp="BIEN|SERVICE") String kind,
                        @NotNull @DecimalMin("0") @Digits(integer=10,fraction=2) BigDecimal unitPrice,
                        @NotNull @Pattern(regexp="CDF|EUR|USD") String currency,
                        @PositiveOrZero @Digits(integer=9, fraction=0) BigDecimal stock) {}

    record StockInput(@NotNull @PositiveOrZero @Digits(integer=9, fraction=0) BigDecimal expected,
                      @NotNull @PositiveOrZero @Digits(integer=9, fraction=0) BigDecimal balance,
                      @NotBlank @Size(max=200) String reason) {}

    @GetMapping("/admin/products/{id}/movements")
    List<StockMovement> movements(@PathVariable long id) {
        return inventory.history(id);
    }

    @PutMapping("/admin/products/{id}/stock")
    Product adjust(@PathVariable long id, @Valid @RequestBody StockInput input) {
        return inventory.adjust(id, input.expected().intValueExact(), input.balance().intValueExact(), input.reason());
    }

    record PriceInput(@NotNull @DecimalMin("0") @Digits(integer=10,fraction=2) BigDecimal unitPrice,
                      @NotNull @Pattern(regexp="CDF|EUR|USD") String currency) {}

    @GetMapping("/customers") List<Customer> customers() {
        return catalog.customers();
    }

    @PostMapping("/customers") @ResponseStatus(HttpStatus.CREATED)
    Customer createCustomer(@Valid @RequestBody CustomerInput input) {
        return catalog.createCustomer(input.name(), input.email(), input.phone(), input.billingAddress());
    }

    @GetMapping("/products") List<Product> products() {
        return catalog.products();
    }

    @PostMapping("/products") @ResponseStatus(HttpStatus.CREATED)
    Product createProduct(@Valid @RequestBody ProductInput input) {
        return catalog.createProduct(input.sku(), input.name(), input.kind(), input.unitPrice(), input.currency(),
                input.stock() == null ? 0 : input.stock().intValueExact());
    }

    @PutMapping("/admin/products/{id}/price")
    Product changePrice(@PathVariable long id, @Valid @RequestBody PriceInput input) {
        return catalog.changePrice(id, input.unitPrice(), input.currency());
    }

    @ExceptionHandler(DataIntegrityViolationException.class) @ResponseStatus(HttpStatus.CONFLICT)
    Map<String,String> duplicate(DataIntegrityViolationException exception) {
        if (exception.getMostSpecificCause() instanceof SQLException sql && "23505".equals(sql.getSQLState())) {
            return Map.of("message", "Cet e-mail ou cette référence existe déjà.");
        }
        throw exception;
    }

}
