package com.example.demo;

import com.example.demo.config.properties.AiServiceProperties;
import com.example.demo.config.properties.CloudinaryProperties;
import com.example.demo.config.properties.CorsProperties;
import com.example.demo.config.properties.FrontendProperties;
import com.example.demo.config.properties.JwtProperties;
import com.example.demo.config.properties.RateLimitProperties;
import com.example.demo.config.properties.StripeProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

@SpringBootApplication
@EnableAsync
@EnableCaching
@EnableMethodSecurity(prePostEnabled = true)
@EnableConfigurationProperties({
        JwtProperties.class,
        CloudinaryProperties.class,
        StripeProperties.class,
        AiServiceProperties.class,
        FrontendProperties.class,
        RateLimitProperties.class,
        CorsProperties.class
})
public class GovtGrievanceSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(GovtGrievanceSystemApplication.class, args);
    }
}
