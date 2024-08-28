package dk.bpas.wfmarchive.core;

import com.github.benmanes.caffeine.cache.Caffeine;
import dk.bpas.wfmarchive.cache.LoggedInUserKeyGenerator;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.cache.interceptor.KeyGenerator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Configuration
@EnableCaching
public class ApplicationCacheConfig {

    @Bean
    public CacheManager cacheManager() {

        final int initialCapacity = 500;
        final int maximumSize = 1000;
        final int expireAfterWriteMinutes = 5;

        List<String> cacheNames = Arrays.asList(
                "config", "documenttypestring", "documenttypeobj", "archivinginstance",
                "folderkeys", "restmappedfield", "documentfield", "restmapping",
                "tenantvalid", "archivevalid", "ismapping", "isdocumenttype", "restdocumenttype",
                "isDocumentTypeSecured", "isUserAccessToDocumentType", "getFolderTypeFromKey",
                "getFieldsFromKey", "getFolderKeys", "getDatabaseName", "getDatabaseUUID",
                "organizationinstance", "getApplicationRole"
        );

        Caffeine<Object, Object> caffeineCacheBuilder =
                Caffeine.newBuilder()
                        .initialCapacity(initialCapacity)
                        .maximumSize(maximumSize)
                        .expireAfterWrite(expireAfterWriteMinutes, TimeUnit.MINUTES);

        CaffeineCacheManager caffeineCacheManager = new CaffeineCacheManager("ARCHIVE");
        caffeineCacheManager.setCacheNames(cacheNames);
        caffeineCacheManager.setCaffeine(caffeineCacheBuilder);

        return caffeineCacheManager;
    }


    @Bean("loggedInUserKeyGenerator")
    public KeyGenerator keyGenerator() {
        return new LoggedInUserKeyGenerator();
    }

}