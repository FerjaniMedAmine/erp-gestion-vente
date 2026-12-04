package erp.sales;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class SecurityConfig {
    @Bean BCryptPasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean UserDetailsService users(JdbcClient db) {
        return username -> {
            var hash = db.sql("SELECT password_hash FROM app_users WHERE username=?")
                    .param(username).query(String.class).optional()
                    .orElseThrow(() -> new UsernameNotFoundException("Compte inconnu"));
            var permissions = db.sql("""
                    SELECT permission_code FROM role_permissions JOIN app_users USING (role_code)
                    WHERE username=?
                    """).param(username).query(String.class).list();
            return User.withUsername(username).password(hash)
                    .authorities(permissions.toArray(String[]::new)).build();
        };
    }

    @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/index.html", "/assets/**", "/favicon.svg", "/error", "/api/csrf").permitAll()
                .requestMatchers("/api/me").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/customers").hasAuthority("customers:read")
                .requestMatchers(HttpMethod.POST, "/api/customers").hasAuthority("customers:create")
                .requestMatchers(HttpMethod.GET, "/api/products").hasAuthority("products:read")
                .requestMatchers(HttpMethod.POST, "/api/products").hasAuthority("products:create")
                .anyRequest().denyAll())
            .exceptionHandling(errors -> errors.authenticationEntryPoint((req, res, e) -> res.setStatus(401)))
            .formLogin(form -> form.loginProcessingUrl("/api/login")
                .successHandler((req, res, auth) -> res.setStatus(204))
                .failureHandler((req, res, e) -> res.setStatus(401)).permitAll())
            .logout(form -> form.logoutUrl("/api/logout").logoutSuccessHandler((req, res, auth) -> res.setStatus(204)))
            .requestCache(cache -> cache.disable()).build();
    }
}
