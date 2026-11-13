package com.example.demo.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "bearer-jwt";

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Government Grievance System API")
                        .version("1.0.0")
                        .description("""
                                REST API for the Government Grievance System.
                                Supports citizen grievance submission with AI-powered classification,
                                officer triage, admin management, and real-time notifications over WebSocket.
                                """)
                        .contact(new Contact().name("Bhavesh Kaushik").email("kaushikbhavesh20@gmail.com"))
                        .license(new License().name("MIT")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Local dev")
                ))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME))
                .components(new Components().addSecuritySchemes(SECURITY_SCHEME_NAME,
                        new SecurityScheme()
                                .name(SECURITY_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Paste a raw JWT (without the 'Bearer ' prefix) from a /login response.")
                ));
    }

    @Bean public GroupedOpenApi authGroup()      { return GroupedOpenApi.builder().group("auth").pathsToMatch("/api/v1/user/**").build(); }
    @Bean public GroupedOpenApi grievanceGroup() { return GroupedOpenApi.builder().group("grievance").pathsToMatch("/api/v1/grievance/**").build(); }
    @Bean public GroupedOpenApi officerGroup()   { return GroupedOpenApi.builder().group("officer").pathsToMatch("/api/v1/officer/**").build(); }
    @Bean public GroupedOpenApi adminGroup()     { return GroupedOpenApi.builder().group("admin").pathsToMatch("/api/v1/admin/**").build(); }
    @Bean public GroupedOpenApi analyticsGroup() { return GroupedOpenApi.builder().group("analytics").pathsToMatch("/api/v1/analytics/**").build(); }
    @Bean public GroupedOpenApi paymentGroup()   { return GroupedOpenApi.builder().group("payment").pathsToMatch("/api/v1/checkout", "/api/v1/webhook", "/api/v1/*/receipt").build(); }
}
