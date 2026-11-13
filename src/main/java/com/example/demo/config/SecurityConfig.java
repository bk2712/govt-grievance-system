package com.example.demo.config;

import com.example.demo.filter.CorrelationIdFilter;
import com.example.demo.filter.JwtAuthenticationFilter;
import com.example.demo.ratelimit.RateLimitFilter;
import com.example.demo.security.CustomAccessDeniedHandler;
import com.example.demo.security.CustomAuthenticationEntryPoint;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.stereotype.Component;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Role-based security: CITIZEN / OFFICER / ADMIN. Stateless (JWT). CSRF off because
 * no cookie-session mutations happen through browsers (OAuth handoff uses short-lived cookie
 * consumed by the SPA in the next tick).
 *
 * Filter order (first-run → last-run):
 *   CorrelationIdFilter (HIGHEST_PRECEDENCE)
 *   RateLimitFilter     (HIGHEST_PRECEDENCE + 10)
 *   JwtAuthenticationFilter   (before UsernamePasswordAuthenticationFilter)
 */
@Component
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtFilter;
    private final RateLimitFilter rateLimitFilter;
    private final CorrelationIdFilter correlationIdFilter;
    private final OAuth2SuccessHandler oauthSuccessHandler;
    private final CustomAuthenticationEntryPoint authEntryPoint;
    private final CustomAccessDeniedHandler accessDeniedHandler;
    private final UrlBasedCorsConfigurationSource corsSource;

    public SecurityConfig(JwtAuthenticationFilter jwtFilter,
                          RateLimitFilter rateLimitFilter,
                          CorrelationIdFilter correlationIdFilter,
                          OAuth2SuccessHandler oauthSuccessHandler,
                          CustomAuthenticationEntryPoint authEntryPoint,
                          CustomAccessDeniedHandler accessDeniedHandler,
                          UrlBasedCorsConfigurationSource corsSource) {
        this.jwtFilter = jwtFilter;
        this.rateLimitFilter = rateLimitFilter;
        this.correlationIdFilter = correlationIdFilter;
        this.oauthSuccessHandler = oauthSuccessHandler;
        this.authEntryPoint = authEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
        this.corsSource = corsSource;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsSource))
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(ex -> ex
                    .authenticationEntryPoint(authEntryPoint)
                    .accessDeniedHandler(accessDeniedHandler))
            .authorizeHttpRequests(auth -> auth
                    // CORS preflights
                    .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                    // Public — docs, actuator, webhook, auth entrypoints
                    .requestMatchers(
                            "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**",
                            "/actuator/health/**", "/actuator/info", "/actuator/prometheus",
                            "/api/v1/webhook",
                            "/api/v1/user/register",
                            "/api/v1/user/login",
                            "/api/v1/user/share-otp",
                            "/api/v1/user/verify-otp",
                            "/api/v1/user/set-new-password",
                            "/api/v1/user/verify-email",
                            "/oauth2/**", "/login/**",
                            "/ws/**"
                    ).permitAll()

                    // Role-scoped
                    .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                    .requestMatchers("/api/v1/officer/**").hasAnyRole("OFFICER", "ADMIN")
                    .requestMatchers("/api/v1/analytics/**").hasAnyRole("OFFICER", "ADMIN")

                    // Everything else requires auth
                    .anyRequest().authenticated())
            .oauth2Login(oauth -> oauth
                    .successHandler(oauthSuccessHandler));

        // Filter chain ordering
        http.addFilterBefore(correlationIdFilter, UsernamePasswordAuthenticationFilter.class);
        http.addFilterAfter(rateLimitFilter, CorrelationIdFilter.class);
        http.addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        // WHY: bcrypt cost 10 is still the OWASP recommended default for 2026 — balances
        // ~100ms/hash on commodity hardware against brute-force cost.
        return new BCryptPasswordEncoder(10);
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
