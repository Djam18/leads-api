package com.djam.leadsapi.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.time.Clock;
import java.time.Duration;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableCaching
@EnableScheduling
@EnableJpaAuditing
public class AppConfig {

    public static final String TENANT_MARKETS_CACHE = "tenantMarketsCatalog";
    public static final String TENANT_TARIFF_CACHE = "tenantActiveTariff";

    @Bean
    public Clock systemUtcClock() {
        return Clock.systemUTC();
    }

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager(TENANT_MARKETS_CACHE, TENANT_TARIFF_CACHE);
        manager.setCaffeine(Caffeine.newBuilder()
                .maximumSize(1_024)
                .expireAfterWrite(Duration.ofMinutes(10))
                .recordStats());
        return manager;
    }

    @Bean
    public OpenAPI leadsOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Leads API — Multi-Tenant Pan-African Health Brokerage SaaS")
                        .version("1.0.0")
                        .description("Multi-tenant quote simulation, idempotent lead ingestion, SSE live floor, and @Version concurrency control."))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
