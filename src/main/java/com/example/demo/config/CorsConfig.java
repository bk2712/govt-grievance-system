package com.example.demo.config;

import com.example.demo.config.properties.CorsProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Env-driven CORS so prod can tighten origins without rebuilding.
 * Headers restricted to what the UI actually sends; credentials enabled for OAuth cookie flow.
 */
@Configuration
public class CorsConfig {

    private static final Logger LOG = LoggerFactory.getLogger(CorsConfig.class);

    @Bean
    public UrlBasedCorsConfigurationSource corsConfigurationSource(CorsProperties props) {
        LOG.info("CORS allowed origins: {}", props.allowedOrigins());
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(props.allowedOrigins());
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Trace-Id", "X-Requested-With"));
        cors.setExposedHeaders(List.of("X-Trace-Id", "Retry-After", "X-RateLimit-Remaining"));
        cors.setAllowCredentials(true);
        cors.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }
}
