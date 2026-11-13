package com.example.demo.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Per-cache TTLs — short for lookups, longer for aggregates. Values are serialized as JSON
 * (not Java native) so cached data survives app restarts and class changes gracefully.
 *
 * WHY the Redis ObjectMapper is private to this class: exposing it as a Spring bean (even
 * un-@Primary) risks Spring MVC's HttpMessageConverter picking it up for every REST response,
 * which would wrap values like java.sql.Timestamp in ["java.sql.Timestamp", 1731234...] arrays
 * and break the frontend. Keeping it local means MVC always uses the Spring Boot default.
 */
@Configuration
public class RedisCacheConfig implements CachingConfigurer {

    public static final String USERS_CACHE          = "users";
    public static final String DEPARTMENTS_CACHE    = "departments";
    public static final String ANALYTICS_CACHE      = "analytics";
    public static final String GRIEVANCE_LOOKUP     = "grievanceLookup";

    private static ObjectMapper buildRedisObjectMapper() {
        BasicPolymorphicTypeValidator ptv = BasicPolymorphicTypeValidator.builder()
                .allowIfSubType("com.example.demo.")
                .allowIfSubType("java.")
                .allowIfSubType("org.springframework.data.")
                .build();
        ObjectMapper om = new ObjectMapper();
        om.registerModule(new JavaTimeModule());
        om.activateDefaultTyping(ptv, ObjectMapper.DefaultTyping.NON_FINAL);
        return om;
    }

    @Bean
    public RedisCacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        var jsonSerializer = new GenericJackson2JsonRedisSerializer(buildRedisObjectMapper());

        RedisCacheConfiguration defaults = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(5))
                .disableCachingNullValues()
                .serializeKeysWith(SerializationPair.fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(SerializationPair.fromSerializer(jsonSerializer));

        Map<String, RedisCacheConfiguration> perCache = new HashMap<>();
        perCache.put(USERS_CACHE,       defaults.entryTtl(Duration.ofMinutes(10)));
        perCache.put(DEPARTMENTS_CACHE, defaults.entryTtl(Duration.ofHours(1)));
        perCache.put(ANALYTICS_CACHE,   defaults.entryTtl(Duration.ofMinutes(2)));
        perCache.put(GRIEVANCE_LOOKUP,  defaults.entryTtl(Duration.ofMinutes(3)));

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaults)
                .withInitialCacheConfigurations(perCache)
                .transactionAware()
                .build();
    }
}
