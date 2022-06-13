package dk.bpas.wfmarchive.core;

import com.github.benmanes.caffeine.cache.Caffeine;
import dk.bpas.wfmarchive.cache.LoggedInUserKeyGenerator;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.cache.interceptor.KeyGenerator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@Configuration
@EnableCaching
public class ApplicationCacheConfig {

    @Bean
    public CacheManager cacheManager() {

        Caffeine<Object, Object> caffeineCacheBuilder =
                Caffeine.newBuilder()
                        .initialCapacity(500)
                        .maximumSize(1000)
                        .expireAfterWrite(10, TimeUnit.MINUTES)
                        .recordStats();

        CaffeineCacheManager caffeineCacheManager = new CaffeineCacheManager(
                "config", "documenttypestring", "documenttypeobj", "archivinginstance", "folderkeys", "restmappedfield", "documentfield", "restmapping", "tenantvalid", "archivevalid", "ismapping", "isdocumenttype", "restdocumenttype");

        caffeineCacheManager.setCaffeine(caffeineCacheBuilder);

        return caffeineCacheManager;
    }


    @Bean("loggedInUserKeyGenerator")
    public KeyGenerator keyGenerator() {
        return new LoggedInUserKeyGenerator();
    }

}