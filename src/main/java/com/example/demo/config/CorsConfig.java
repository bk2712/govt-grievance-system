package com.example.demo.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig {
    private static final Logger LOG= LoggerFactory.getLogger(CorsConfig.class);


    @Bean
    public WebMvcConfigurer corsConfigurer() {
        LOG.info("Cors are now enabled Man!!!");
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                LOG.info("Registry ===> {}", registry);

                registry.addMapping("/**")
                        .allowedOrigins("http://localhost:5173") // FE is running at this port
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS") // allowed http method
                        .allowedHeaders("Authorization", "Content-Type") // allowed headers
                        .allowCredentials(true); // if this is set as false then authoriation headers and session will not be shared by browser even if it is set in FE code
            }
        };
    }
}
