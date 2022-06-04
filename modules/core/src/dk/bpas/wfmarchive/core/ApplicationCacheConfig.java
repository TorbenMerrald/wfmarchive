package dk.bpas.wfmarchive.core;

import com.github.benmanes.caffeine.cache.Caffeine;
import dk.bpas.wfmarchive.cache.LoggedInUserKeyGenerator;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCache;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.cache.interceptor.KeyGenerator;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

@EnableCaching
@Configuration
public class ApplicationCacheConfig {
    @Bean
    public CacheManager cacheManager() {
        // return new ConcurrentMapCacheManager("config");

        CaffeineCacheManager caffeineCacheManager = new CaffeineCacheManager(
                "config");

        return caffeineCacheManager;
    }

    Caffeine<Object, Object> caffeineCacheBuilder() {
        return Caffeine.newBuilder()
                .initialCapacity(500)
                .maximumSize(1000)
                .expireAfterWrite(10, TimeUnit.MINUTES)
                .recordStats();
    }

    @Bean("loggedInUserKeyGenerator")
    public KeyGenerator keyGenerator() {
        return new LoggedInUserKeyGenerator();
    }
}