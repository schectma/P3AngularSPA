package com.p3ngSPA.backend.security;

import java.io.IOException;
import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.cors.CorsConfigurationSource;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, CsrfTokenRepository csrfRepo,
                                    SecurityContextRepository contextRepo) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()

                // Swagger UI and the OpenAPI document
                .requestMatchers("/swagger-ui.html", "/swagger-ui/**",
                        "/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml").permitAll()
                .requestMatchers("/openapi.yaml").permitAll()

                // Actuator: health and info are public, everything else is admin only
                .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                .requestMatchers("/actuator/**").hasRole("ADMIN")

                // Admin only
                .requestMatchers(HttpMethod.POST, "/products", "/categories").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/products/*", "/categories/*").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/products/*", "/categories/*",
                        "/reports/*/remove-listing").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/reports").hasRole("ADMIN")

                // Public
                .requestMatchers(HttpMethod.POST, "/login", "/register").permitAll()
                .requestMatchers(HttpMethod.GET,
                        "/listings", "/listings/*", "/listings/*/bids",
                        "/seller/*/reviews", "/seller/*/listings",
                        "/sellers/*/reviews", "/sellers/*/listings",
                        "/search", "/user/*", "/register/email-available",
                        "/products", "/products/*", "/products/*/listings",
                        "/categories", "/health", "/uploads/listings/**").permitAll()

                // Everything else needs a logged-in user
                .anyRequest().authenticated())

            // spa() sets up the XSRF-TOKEN cookie / X-XSRF-TOKEN header pattern.
            // The repository is replaced so the cookie path can be "/".
            .csrf(csrf -> csrf.spa().csrfTokenRepository(csrfRepo))
            //.csrf(csrf -> csrf.disable())
            //enabling cors
            .cors(Customizer.withDefaults())

            .securityContext(context -> context.securityContextRepository(contextRepo))

            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((req, res, e) ->
                        writeError(res, 401, "unauthorized", "Login required"))
                .accessDeniedHandler((req, res, e) ->
                        writeError(res, 403, "forbidden", "Not allowed")))

            .logout(logout -> logout
                .logoutUrl("/logout")
                .deleteCookies("session-id")
                .logoutSuccessHandler((req, res, authentication) -> {
                    csrfRepo.saveToken(csrfRepo.generateToken(req), req, res);
                    res.setStatus(204);
                }));

        return http.build();
    }

    private static void writeError(HttpServletResponse res, int status, String code, String message)
            throws IOException {
        res.setStatus(status);
        res.setContentType("application/json");
        res.getWriter().write(
                "{\"error\":{\"code\":\"%s\",\"message\":\"%s\"}}".formatted(code, message));
    }

    @Bean
    CsrfTokenRepository csrfTokenRepository() {
        CookieCsrfTokenRepository repo = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repo.setCookiePath("/");
        return repo;
    }

    @Bean
    SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    /** Run at login: new session ID (stops session fixation) and new CSRF token. */
    @Bean
    SessionAuthenticationStrategy sessionStrategy(CsrfTokenRepository csrfRepo) {
        return new CompositeSessionAuthenticationStrategy(List.of(
                new ChangeSessionIdAuthenticationStrategy(),
                new CsrfAuthenticationStrategy(csrfRepo)));
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder(); // BCrypt
    }

    @Bean
    AuthenticationManager authenticationManager(UserDetailsService users, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }
}