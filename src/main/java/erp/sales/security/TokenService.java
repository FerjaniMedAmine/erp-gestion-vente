package erp.sales.security;

import java.time.Duration;
import java.time.Instant;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class TokenService {
    static final String ISSUER = "gestion-vente";
    private static final Duration SESSION_DURATION = Duration.ofMinutes(30);
    private final JwtEncoder encoder;

    public TokenService(JwtEncoder encoder) {
        this.encoder = encoder;
    }

    public enum Role {
        ADMIN("admin"), CUSTOMER("order");

        private final String scope;

        Role(String scope) { this.scope = scope; }
    }

    public record Session(String token, Role role, String name, String email, Instant expiresAt) {}

    public Session issue(String subject, Role role, String name, String email) {
        var now = Instant.now();
        var expiry = now.plus(SESSION_DURATION);
        var claims = JwtClaimsSet.builder().issuer(ISSUER).subject(subject)
                .issuedAt(now).expiresAt(expiry).claim("scope", role.scope).build();
        return new Session(encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue(), role, name, email, expiry);
    }
}
