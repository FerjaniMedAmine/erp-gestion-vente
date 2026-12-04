package erp.sales;

import java.math.BigDecimal;
import java.util.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class CatalogController {
    private final JdbcClient db;
    CatalogController(JdbcClient db) { this.db = db; }

    record Customer(long id, String name, String email, String phone, String billingAddress) {}
    record CustomerInput(@NotBlank @Size(max=150) String name, @NotBlank @Email @Size(max=254) String email,
                         @Size(max=40) String phone, @Size(max=300) String billingAddress) {}
    record Product(long id, String sku, String name, String kind, BigDecimal unitPrice, String currency) {}
    record ProductInput(@NotBlank @Pattern(regexp="[a-zA-Z0-9][a-zA-Z0-9._-]{0,49}") String sku,
                        @NotBlank @Size(max=150) String name, @NotNull @Pattern(regexp="BIEN|SERVICE") String kind,
                        @NotNull @DecimalMin("0") @Digits(integer=10,fraction=2) BigDecimal unitPrice,
                        @NotNull @Pattern(regexp="CDF|EUR|USD") String currency) {}

    @GetMapping("/csrf") Map<String,String> csrf(CsrfToken token) {
        return Map.of("token", token.getToken(), "header", token.getHeaderName());
    }
    @GetMapping("/me") Map<String,Object> me(Authentication user) {
        return Map.of("username", user.getName(), "permissions",
                user.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList());
    }

    @GetMapping("/customers") List<Customer> customers() {
        return db.sql("SELECT * FROM customers ORDER BY name, id").query(Customer.class).list();
    }
    @PostMapping("/customers") @ResponseStatus(HttpStatus.CREATED)
    Customer createCustomer(@Valid @RequestBody CustomerInput input) {
        return db.sql("""
                INSERT INTO customers(name,email,phone,billing_address) VALUES (?,?,?,?) RETURNING *
                """).params(input.name().strip(), input.email().strip().toLowerCase(Locale.ROOT),
                    Objects.toString(input.phone(),"").strip(), Objects.toString(input.billingAddress(),"").strip())
                .query(Customer.class).single();
    }
    @GetMapping("/products") List<Product> products() {
        return db.sql("SELECT * FROM products ORDER BY name, id").query(Product.class).list();
    }
    @PostMapping("/products") @ResponseStatus(HttpStatus.CREATED)
    Product createProduct(@Valid @RequestBody ProductInput input) {
        return db.sql("""
                INSERT INTO products(sku,name,kind,unit_price,currency) VALUES (?,?,?,?,?) RETURNING *
                """).params(input.sku().toUpperCase(Locale.ROOT), input.name().strip(),
                    input.kind(), input.unitPrice(), input.currency()).query(Product.class).single();
    }
    @ExceptionHandler(DuplicateKeyException.class) @ResponseStatus(HttpStatus.CONFLICT)
    Map<String,String> duplicate() { return Map.of("message", "Cet e-mail ou cette référence existe déjà."); }
    @ExceptionHandler(MethodArgumentNotValidException.class) @ResponseStatus(HttpStatus.BAD_REQUEST)
    Map<String,String> invalid() { return Map.of("message", "Vérifiez les champs et leurs formats."); }
}
