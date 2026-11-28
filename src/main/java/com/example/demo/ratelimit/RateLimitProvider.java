package com.example.demo.ratelimit;

import com.example.demo.config.properties.RateLimitProperties;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.distributed.ExpirationAfterWriteStrategy;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import io.github.bucket4j.redis.lettuce.cas.LettuceBasedProxyManager;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.codec.ByteArrayCodec;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Centralises bucket configuration + the Redis-backed proxy manager so filters just ask
 * for the right bucket by key and don't carry Bucket4j wiring themselves.
 */
@Component
public class RateLimitProvider {

    private static final Logger LOG = LoggerFactory.getLogger(RateLimitProvider.class);

    private final RateLimitProperties props;
    private final String redisHost;
    private final int redisPort;
    private final String redisPassword;
    private final boolean redisSsl;

    private RedisClient redisClient;
    private StatefulRedisConnection<byte[], byte[]> connection;
    private ProxyManager<byte[]> proxyManager;

    public RateLimitProvider(RateLimitProperties props,
                             @Value("${spring.data.redis.host:localhost}") String redisHost,
                             @Value("${spring.data.redis.port:6379}") int redisPort,
                             @Value("${spring.data.redis.password:}") String redisPassword,
                             @Value("${spring.data.redis.ssl.enabled:false}") boolean redisSsl) {
        this.props = props;
        this.redisHost = redisHost;
        this.redisPort = redisPort;
        this.redisPassword = redisPassword;
        this.redisSsl = redisSsl;
    }

    @PostConstruct
    void init() {
        RedisURI.Builder builder = RedisURI.builder().withHost(redisHost).withPort(redisPort);
        if (redisPassword != null && !redisPassword.isBlank()) {
            builder.withPassword(redisPassword.toCharArray());
        }
        // WHY: Upstash (and most managed Redis) is TLS-only — without this, Lettuce opens
        // a plaintext socket and the server closes it immediately ("Connection closed prematurely").
        if (redisSsl) {
            builder.withSsl(true);
        }
        redisClient = RedisClient.create(builder.build());
        // WHY: Bucket4j's LettuceBasedProxyManager is parameterised on the key type —
        // the proxy manager we expose must match, so we use byte[] keys end-to-end.
        connection = redisClient.connect(ByteArrayCodec.INSTANCE);
        proxyManager = LettuceBasedProxyManager
                .builderFor(connection)
                .withExpirationStrategy(ExpirationAfterWriteStrategy.fixedTimeToLive(Duration.ofMinutes(10)))
                .build();
        LOG.info("Rate-limit provider initialised against Redis {}:{}", redisHost, redisPort);
    }

    @PreDestroy
    void close() {
        if (connection != null) connection.close();
        if (redisClient != null) redisClient.shutdown();
    }

    public ProxyManager<byte[]> proxyManager() { return proxyManager; }

    public BucketConfiguration authBucket() {
        return BucketConfiguration.builder()
                .addLimit(Bandwidth.builder()
                        .capacity(props.authPerMinute())
                        .refillGreedy(props.authPerMinute(), Duration.ofMinutes(1))
                        .build())
                .build();
    }

    public BucketConfiguration otpBucket() {
        return BucketConfiguration.builder()
                .addLimit(Bandwidth.builder()
                        .capacity(props.otpPerHour())
                        .refillGreedy(props.otpPerHour(), Duration.ofHours(1))
                        .build())
                .build();
    }
}
