package erp.sales.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;
import erp.sales.model.CustomerAccount;
import erp.sales.repository.CustomerAccountRepository;
import erp.sales.security.TokenService;
import erp.sales.security.TokenService.Role;
import erp.sales.security.TokenService.Session;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountService {
    private final CustomerAccountRepository accounts;
    private final CatalogService catalog;
    private final PasswordEncoder passwords;
    private final TokenService tokens;
    private final String adminEmail;
    private final String adminHash;
    private final String dummyHash;

    public AccountService(CustomerAccountRepository accounts, CatalogService catalog, PasswordEncoder passwords,
                          TokenService tokens, @Value("${sales.admin.email}") String adminEmail,
                          @Value("${sales.admin.password}") String adminPassword) {
        this.accounts = accounts;
        this.catalog = catalog;
        this.passwords = passwords;
        this.tokens = tokens;
        this.adminEmail = normalize(adminEmail);
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
        if (adminPassword.isEmpty()) {
            this.adminHash = null;
        } else {
            if (adminPassword.length() < 12 || isTooLong(adminPassword)) {
                throw new IllegalArgumentException("SALES_ADMIN_PASSWORD doit contenir de 12 caractères à 72 octets.");
            }
            this.adminHash = passwords.encode(adminPassword);
        }
    }

    @Transactional
    public Session register(String name, String email, String password) {
        var address = normalize(email);
        if (adminEmail.equals(address)) {
            throw unavailableEmail();
        }
        if (isTooLong(password)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le mot de passe dépasse 72 octets.");
        }
        var hash = passwords.encode(password);
        try {
            var customer = catalog.createCustomer(name, address, null, null);
            return customerSession(accounts.saveAndFlush(new CustomerAccount(customer, hash)));
        } catch (DataIntegrityViolationException exception) {
            throw unavailableEmail();
        }
    }

    @Transactional(readOnly = true)
    public Session login(String email, String password) {
        var address = normalize(email);
        if (isTooLong(password)) {
            throw invalidLogin();
        }
        if (adminEmail.equals(address)) {
            if (passwords.matches(password, adminHash == null ? dummyHash : adminHash) && adminHash != null) {
                return tokens.issue("admin", Role.ADMIN, "Administration", adminEmail);
            }
            throw invalidLogin();
        }
        var account = accounts.findByCustomer_Email(address);
        if (!passwords.matches(password, account.map(CustomerAccount::getPasswordHash).orElse(dummyHash))
                || account.isEmpty()) {
            throw invalidLogin();
        }
        return customerSession(account.get());
    }

    private Session customerSession(CustomerAccount account) {
        return tokens.issue(account.getId().toString(), Role.CUSTOMER,
                account.getCustomer().getName(), account.getCustomer().getEmail());
    }

    private static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private static boolean isTooLong(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > 72;
    }

    private static ResponseStatusException invalidLogin() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "E-mail ou mot de passe incorrect.");
    }

    private static ResponseStatusException unavailableEmail() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Cette adresse e-mail est déjà utilisée.");
    }
}
