package erp.sales.controller;

import erp.sales.security.TokenService.Session;
import erp.sales.service.AccountService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
class AuthController {
    private final AccountService accounts;

    AuthController(AccountService accounts) {
        this.accounts = accounts;
    }

    record Registration(@NotBlank @Size(max = 150) String name, @NotBlank @Email @Size(max = 254) String email,
                        @NotBlank @Size(min = 8, max = 72) String password) {}

    record Login(@NotBlank @Email @Size(max = 254) String email, @NotBlank @Size(max = 72) String password) {}

    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
    Session register(@Valid @RequestBody Registration input) {
        return accounts.register(input.name(), input.email(), input.password());
    }

    @PostMapping("/login")
    Session login(@Valid @RequestBody Login input) {
        return accounts.login(input.email(), input.password());
    }
}
