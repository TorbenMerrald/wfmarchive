package dk.bpas.wfmarchive.core;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.apache.camel.language.Bean;
import org.springframework.stereotype.Component;

@Component(CaffeineConfig.NAME)
public class CaffeineConfig {
    public static final String NAME = "wfmarchive_CaffeineConfig";

    
}