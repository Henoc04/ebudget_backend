package com.expertise.ebudget.budget.cache;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class CacheConfig {

    @Bean
    public Caffeine<Object, Object> caffeineConfig() {
        return Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofMinutes(5))
                .maximumSize(2000)
                .recordStats();
    }

    @Bean
    public CacheManager cacheManager(Caffeine<Object, Object> caffeine) {
        CaffeineCacheManager cacheManager = new CaffeineCacheManager(
                "Budgets",
                "BudgetById",
                "BudgetsByCenter",
                "Activities",
                "subactivities",
                "Nomenclatures",
                "NomenclatureCategories",
                "Financings",
                "BalanceByBudget",
                "NomenclatureBalance"
        );
        cacheManager.setCaffeine(caffeine);
        return cacheManager;
    }
}
